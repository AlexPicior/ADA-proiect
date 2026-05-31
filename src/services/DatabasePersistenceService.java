package services;

import models.ParkingSpot;
import models.ParkingZone;
import models.Reservation;
import models.User;

import java.util.List;
import java.util.Map;

public class DatabasePersistenceService implements PersistenceService {
    private final DatabaseManager databaseManager;

    public DatabasePersistenceService() {
        this.databaseManager = new DatabaseManager();
    }

    @Override
    public void initialize() {
        ParkingDataUtil.loadConfig();
        databaseManager.initializeSchema();
    }

    @Override
    public Map<String, ParkingZone> loadParkingZones() {
        Map<String, ParkingZone> parkingZones = databaseManager.loadParkingZones();
        if (parkingZones.isEmpty()) {
            ParkingDataUtil.loadParkingData(parkingZones);
            databaseManager.syncParkingSpots(ParkingDataUtil.flattenParkingSpots(parkingZones));
        }
        return parkingZones;
    }

    @Override
    public List<Reservation> loadReservations(Map<String, ParkingZone> parkingZones) {
        return databaseManager.loadReservations(parkingZones);
    }

    @Override
    public User findUserByEmail(String email) {
        return databaseManager.findUserByEmail(email);
    }

    @Override
    public void saveUser(User user) {
        databaseManager.saveUser(user);
    }

    @Override
    public void syncParkingSpots(List<ParkingSpot> spots) {
        databaseManager.syncParkingSpots(spots);
    }

    @Override
    public void syncReservations(List<Reservation> reservations) {
        databaseManager.syncReservations(reservations);
    }
}