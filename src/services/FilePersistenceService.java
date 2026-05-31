package services;

import models.ParkingSpot;
import models.ParkingZone;
import models.Reservation;
import models.User;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FilePersistenceService implements PersistenceService {
    @Override
    public void initialize() {
        ParkingDataUtil.loadConfig();
    }

    @Override
    public Map<String, ParkingZone> loadParkingZones() {
        Map<String, ParkingZone> parkingZones = new LinkedHashMap<>();
        ParkingDataUtil.loadParkingData(parkingZones);
        return parkingZones;
    }

    @Override
    public List<Reservation> loadReservations(Map<String, ParkingZone> parkingZones) {
        return ParkingDataUtil.loadReservations(parkingZones);
    }

    @Override
    public User findUserByEmail(String email) {
        return ParkingDataUtil.findUserByEmail(email);
    }

    @Override
    public void saveUser(User user) {
        ParkingDataUtil.saveOrUpdateUser(user);
    }

    @Override
    public void syncParkingSpots(List<ParkingSpot> spots) {
        ParkingDataUtil.saveParkingData(spots);
    }

    @Override
    public void syncReservations(List<Reservation> reservations) {
        ParkingDataUtil.saveReservations(reservations);
    }
}