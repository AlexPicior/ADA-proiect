package services;
import models.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.*;

public class ParkingDataUtil {
    private static final String PARKING_DATA_FILE = "parking_data.csv";
    private static final String USER_DATA_FILE = "user_data.txt";
    private static final String RESERVATION_DATA_FILE = "reservation_data.txt";
    private static final String LOCATION_DATA_FILE = "location_data.txt";
    private static Properties props = new Properties();

    public static void loadConfig() {
        try (FileInputStream in = new FileInputStream("config.properties")) {
            props.load(in);
        } catch (IOException e) {
            props.setProperty("PREMIUM_DISCOUNT_PERCENTAGE", "15");
            props.setProperty("MIN_RESERVATION_MINUTES", "30");
        }
    }

    public static double getDoubleProperty(String key) {
        return Double.parseDouble(props.getProperty(key, "0"));
    }

    public static void loadParkingData(Map<String, ParkingZone> zones) {
        Path parkingFile = Path.of(PARKING_DATA_FILE);
        if (!Files.exists(parkingFile)) {
            ParkingZone defaultZone = new ParkingZone("UVT-AREA", 1.0, "Zona UVT");
            defaultZone.addSpot(new ParkingSpot("T001", "UVT-AREA", 45.7489, 21.2269, 5.0, 10.0));
            zones.put(defaultZone.getZoneName(), defaultZone);
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(parkingFile)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmedLine = line.trim();
                if (trimmedLine.isEmpty()) {
                    continue;
                }

                String[] parts = trimmedLine.split(",");
                if (parts.length < 6) {
                    continue;
                }

                String spotId = parts[0].trim();
                String zoneName = parts[1].trim().toUpperCase();
                double latitude = Double.parseDouble(parts[2].trim());
                double longitude = Double.parseDouble(parts[3].trim());
                double rating = Double.parseDouble(parts[4].trim());
                double hourlyRate = Double.parseDouble(parts[5].trim());

                ParkingZone zone = zones.computeIfAbsent(
                        zoneName,
                        key -> new ParkingZone(key, 1.0, "Zona " + key)
                );
                zone.addSpot(new ParkingSpot(spotId, zoneName, latitude, longitude, rating, hourlyRate));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut încărca datele de parcare din fișier.", e);
        }
    }

    public static List<ParkingSpot> flattenParkingSpots(Map<String, ParkingZone> zones) {
        List<ParkingSpot> spots = new ArrayList<>();
        for (ParkingZone zone : zones.values()) {
            spots.addAll(zone.getSpots().values());
        }
        return spots;
    }

    public static void saveParkingData(List<ParkingSpot> spots) {
        List<String> lines = new ArrayList<>();
        for (ParkingSpot spot : spots) {
            lines.add(String.join(",",
                    spot.getSpotId(),
                    spot.getZone(),
                    String.valueOf(spot.getLatitude()),
                    String.valueOf(spot.getLongitude()),
                    "5.0",
                    String.valueOf(spot.getHourlyRate())
            ));
        }

        try {
            Files.write(Path.of(PARKING_DATA_FILE), lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut salva datele de parcare în fișier.", e);
        }
    }

    public static List<User> loadUsers() {
        Path userFile = Path.of(USER_DATA_FILE);
        List<User> users = new ArrayList<>();
        if (!Files.exists(userFile)) {
            return users;
        }

        try (BufferedReader reader = Files.newBufferedReader(userFile)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmedLine = line.trim();
                if (trimmedLine.isEmpty()) {
                    continue;
                }

                String[] parts = trimmedLine.split(",");
                if (parts.length < 4) {
                    continue;
                }

                String userId = parts[0].trim();
                String name = parts[1].trim();
                String email = parts[2].trim().toLowerCase();
                boolean premium = Boolean.parseBoolean(parts[3].trim());
                String password = parts.length > 4 ? parts[4].trim() : "";
                double balance = parts.length > 5 ? Double.parseDouble(parts[5].trim()) : 500.0;
                users.add(new User(userId, name, email, password, premium, balance));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut încărca utilizatorii din fișier.", e);
        }

        return users;
    }

    public static User findUserByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }

        String normalizedEmail = email.trim().toLowerCase();
        for (User user : loadUsers()) {
            if (user.getEmail().equalsIgnoreCase(normalizedEmail)) {
                return user;
            }
        }
        return null;
    }

    public static void saveOrUpdateUser(User user) {
        if (user == null) {
            return;
        }

        List<User> users = loadUsers();
        boolean updated = false;
        for (int index = 0; index < users.size(); index++) {
            if (users.get(index).getEmail().equalsIgnoreCase(user.getEmail())) {
                users.set(index, user);
                updated = true;
                break;
            }
        }
        if (!updated) {
            users.add(user);
        }
        saveUsers(users);
    }

    public static List<Reservation> loadReservations(Map<String, ParkingZone> zones) {
        Path reservationFile = Path.of(RESERVATION_DATA_FILE);
        List<Reservation> reservations = new ArrayList<>();
        if (!Files.exists(reservationFile)) {
            return reservations;
        }

        try (BufferedReader reader = Files.newBufferedReader(reservationFile)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmedLine = line.trim();
                if (trimmedLine.isEmpty()) {
                    continue;
                }

                String[] parts = trimmedLine.split(",");
                if (parts.length < 5) {
                    continue;
                }

                String reservationId = parts[0].trim();
                String userEmail = parts[1].trim().toLowerCase();
                String spotId = parts[2].trim();
                LocalDateTime start = LocalDateTime.parse(parts[3].trim());
                LocalDateTime end = LocalDateTime.parse(parts[4].trim());

                User reservationUser = findUserByEmail(userEmail);
                if (reservationUser == null) {
                    reservationUser = new User("U1", userEmail, userEmail, "", true, 500.0);
                }

                ParkingSpot spot = null;
                for (ParkingZone zone : zones.values()) {
                    spot = zone.getSpot(spotId);
                    if (spot != null) {
                        break;
                    }
                }

                if (spot == null) {
                    continue;
                }

                spot.setReserved(true);
                reservations.add(new Reservation(reservationId, reservationUser, spot, start, end));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut încărca rezervările din fișier.", e);
        }

        return reservations;
    }

    public static void saveUsers(List<User> users) {
        List<String> lines = new ArrayList<>();
        for (User user : users) {
            lines.add(String.join(",",
                    user.getUserId(),
                    user.getName(),
                    user.getEmail(),
                    String.valueOf(user.isPremium()),
                    user.getPassword(),
                    String.valueOf(user.getBalance())
            ));
        }

        try {
            Files.write(Path.of(USER_DATA_FILE), lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut salva utilizatorii în fișier.", e);
        }
    }

    public static void saveReservations(List<Reservation> reservations) {
        List<String> lines = new ArrayList<>();
        for (Reservation reservation : reservations) {
            lines.add(String.join(",",
                    reservation.getId(),
                    reservation.getUser().getEmail(),
                    reservation.getSpot().getSpotId(),
                    reservation.getStartTime().toString(),
                    reservation.getEndTime().toString()
            ));
        }

        try {
            Files.write(Path.of(RESERVATION_DATA_FILE), lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut salva rezervările în fișier.", e);
        }
    }

    public static LocationService.LocationInfo loadSavedLocation() {
        Path locationFile = Path.of(LOCATION_DATA_FILE);
        if (!Files.exists(locationFile)) {
            return null;
        }

        try {
            String line = Files.readString(locationFile).trim();
            if (line.isEmpty()) {
                return null;
            }

            String[] parts = line.split(",");
            if (parts.length < 3) {
                return null;
            }

            return new LocationService.LocationInfo(
                    parts[0].trim(),
                    Double.parseDouble(parts[1].trim()),
                    Double.parseDouble(parts[2].trim()),
                    "Salvată local",
                    false
            );
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut încărca locația salvată.", e);
        }
    }

    public static void saveLocation(LocationService.LocationInfo locationInfo) {
        if (locationInfo == null) {
            return;
        }

        String line = String.join(",",
                locationInfo.cityName(),
                String.valueOf(locationInfo.latitude()),
                String.valueOf(locationInfo.longitude())
        );

        try {
            Files.writeString(Path.of(LOCATION_DATA_FILE), line, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Nu am putut salva locația aleasă.", e);
        }
    }
}