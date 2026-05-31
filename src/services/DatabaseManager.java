package services;

import models.ParkingSpot;
import models.ParkingZone;
import models.Reservation;
import models.User;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public class DatabaseManager {
    private static final String CONFIG_FILE = "config.properties";

    private final boolean enabled;
    private final String url;
    private final String user;
    private final String password;

    public DatabaseManager() {
        Properties properties = loadProperties();
        this.enabled = Boolean.parseBoolean(properties.getProperty("DB_ENABLED", "false"));
        this.url = properties.getProperty("DB_URL", "jdbc:postgresql://localhost:5432/smart_parking");
        this.user = properties.getProperty("DB_USER", "postgres");
        this.password = properties.getProperty("DB_PASSWORD", "postgres");
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void initializeSchema() {
        if (!enabled) {
            return;
        }

        String usersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    user_id VARCHAR(50) PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(150) UNIQUE NOT NULL,
                    password VARCHAR(150) NOT NULL,
                    premium BOOLEAN NOT NULL,
                    balance DOUBLE PRECISION NOT NULL
                )
                """;
        String spotsTable = """
                CREATE TABLE IF NOT EXISTS parking_spots (
                    spot_id VARCHAR(50) PRIMARY KEY,
                    zone_name VARCHAR(100) NOT NULL,
                    latitude DOUBLE PRECISION NOT NULL,
                    longitude DOUBLE PRECISION NOT NULL,
                    rating DOUBLE PRECISION NOT NULL,
                    hourly_rate DOUBLE PRECISION NOT NULL
                )
                """;
        String reservationsTable = """
                CREATE TABLE IF NOT EXISTS reservations (
                    reservation_id VARCHAR(50) PRIMARY KEY,
                    user_email VARCHAR(150) NOT NULL,
                    spot_id VARCHAR(50) NOT NULL,
                    start_time TIMESTAMP NOT NULL,
                    end_time TIMESTAMP NOT NULL,
                    FOREIGN KEY (user_email) REFERENCES users(email),
                    FOREIGN KEY (spot_id) REFERENCES parking_spots(spot_id)
                )
                """;

        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(usersTable);
            statement.execute(spotsTable);
            statement.execute(reservationsTable);
        } catch (SQLException ex) {
            throw new IllegalStateException("Nu am putut inițializa schema bazei de date.", ex);
        }
    }

    public Map<String, ParkingZone> loadParkingZones() {
        Map<String, ParkingZone> zones = new LinkedHashMap<>();
        if (!enabled) {
            return zones;
        }

        String sql = "SELECT spot_id, zone_name, latitude, longitude, rating, hourly_rate FROM parking_spots ORDER BY zone_name, spot_id";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                String zoneName = resultSet.getString("zone_name");
                ParkingZone zone = zones.computeIfAbsent(zoneName,
                        key -> new ParkingZone(key, 1.0, "Zona " + key));
                ParkingSpot spot = new ParkingSpot(
                        resultSet.getString("spot_id"),
                        zoneName,
                        resultSet.getDouble("latitude"),
                        resultSet.getDouble("longitude"),
                        resultSet.getDouble("rating"),
                        resultSet.getDouble("hourly_rate")
                );
                zone.addSpot(spot);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Nu am putut încărca parcările din baza de date.", ex);
        }
        return zones;
    }

    public List<Reservation> loadReservations(Map<String, ParkingZone> parkingZones) {
        List<Reservation> reservations = new ArrayList<>();
        if (!enabled) {
            return reservations;
        }

        String sql = """
                SELECT r.reservation_id, r.user_email, r.start_time, r.end_time,
                       s.spot_id, s.zone_name, s.latitude, s.longitude, s.rating, s.hourly_rate,
                       u.user_id, u.name, u.password, u.premium, u.balance
                FROM reservations r
                JOIN parking_spots s ON s.spot_id = r.spot_id
                JOIN users u ON u.email = r.user_email
                ORDER BY r.start_time
                """;
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                String zoneName = resultSet.getString("zone_name");
                ParkingZone zone = parkingZones.computeIfAbsent(zoneName,
                        key -> new ParkingZone(key, 1.0, "Zona " + key));

                ParkingSpot spot = zone.getSpot(resultSet.getString("spot_id"));
                if (spot == null) {
                    spot = new ParkingSpot(
                            resultSet.getString("spot_id"),
                            zoneName,
                            resultSet.getDouble("latitude"),
                            resultSet.getDouble("longitude"),
                            resultSet.getDouble("rating"),
                            resultSet.getDouble("hourly_rate")
                    );
                    zone.addSpot(spot);
                }
                spot.setReserved(true);

                User reservationUser = new User(
                        resultSet.getString("user_id"),
                        resultSet.getString("name"),
                        resultSet.getString("user_email"),
                        resultSet.getString("password"),
                        resultSet.getBoolean("premium"),
                        resultSet.getDouble("balance")
                );

                reservations.add(new Reservation(
                        resultSet.getString("reservation_id"),
                        reservationUser,
                        spot,
                        resultSet.getTimestamp("start_time").toLocalDateTime(),
                        resultSet.getTimestamp("end_time").toLocalDateTime()
                ));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Nu am putut încărca rezervările din baza de date.", ex);
        }

        return reservations;
    }

    public User findUserByEmail(String email) {
        if (!enabled) {
            return null;
        }

        String sql = "SELECT user_id, name, email, password, premium, balance FROM users WHERE email = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                return new User(
                        resultSet.getString("user_id"),
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("password"),
                        resultSet.getBoolean("premium"),
                        resultSet.getDouble("balance")
                );
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Nu am putut încărca utilizatorul din baza de date.", ex);
        }
    }

    public void saveUser(User userToSave) {
        if (!enabled || userToSave == null) {
            return;
        }

        String sql = """
                INSERT INTO users (user_id, name, email, password, premium, balance)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (email) DO UPDATE SET
                    user_id = EXCLUDED.user_id,
                    name = EXCLUDED.name,
                    password = EXCLUDED.password,
                    premium = EXCLUDED.premium,
                    balance = EXCLUDED.balance
                """;
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userToSave.getUserId());
            statement.setString(2, userToSave.getName());
            statement.setString(3, userToSave.getEmail());
            statement.setString(4, userToSave.getPassword());
            statement.setBoolean(5, userToSave.isPremium());
            statement.setDouble(6, userToSave.getBalance());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Nu am putut salva utilizatorul în baza de date.", ex);
        }
    }

    public void syncParkingSpots(List<ParkingSpot> spots) {
        if (!enabled) {
            return;
        }

        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement clearReservations = connection.prepareStatement("DELETE FROM reservations");
                 PreparedStatement clearSpots = connection.prepareStatement("DELETE FROM parking_spots");
                 PreparedStatement insertSpot = connection.prepareStatement(
                         "INSERT INTO parking_spots (spot_id, zone_name, latitude, longitude, rating, hourly_rate) VALUES (?, ?, ?, ?, ?, ?)")) {
                clearReservations.executeUpdate();
                clearSpots.executeUpdate();

                for (ParkingSpot spot : spots) {
                    insertSpot.setString(1, spot.getSpotId());
                    insertSpot.setString(2, spot.getZone());
                    insertSpot.setDouble(3, spot.getLatitude());
                    insertSpot.setDouble(4, spot.getLongitude());
                    insertSpot.setDouble(5, 5.0);
                    insertSpot.setDouble(6, spot.getHourlyRate());
                    insertSpot.addBatch();
                }
                insertSpot.executeBatch();
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Nu am putut sincroniza locurile de parcare în baza de date.", ex);
        }
    }

    public void syncReservations(List<Reservation> reservations) {
        if (!enabled) {
            return;
        }

        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement clearReservations = connection.prepareStatement("DELETE FROM reservations");
                 PreparedStatement insertReservation = connection.prepareStatement(
                         "INSERT INTO reservations (reservation_id, user_email, spot_id, start_time, end_time) VALUES (?, ?, ?, ?, ?)")) {
                clearReservations.executeUpdate();

                for (Reservation reservation : reservations) {
                    saveUser(reservation.getUser());
                    insertReservation.setString(1, reservation.getId());
                    insertReservation.setString(2, reservation.getUser().getEmail());
                    insertReservation.setString(3, reservation.getSpot().getSpotId());
                    insertReservation.setTimestamp(4, Timestamp.valueOf(reservation.getStartTime()));
                    insertReservation.setTimestamp(5, Timestamp.valueOf(reservation.getEndTime()));
                    insertReservation.addBatch();
                }
                insertReservation.executeBatch();
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Nu am putut sincroniza rezervările în baza de date.", ex);
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private Properties loadProperties() {
        Properties properties = new Properties();
        try (FileInputStream input = new FileInputStream(CONFIG_FILE)) {
            properties.load(input);
        } catch (IOException ignored) {
        }
        return properties;
    }
}