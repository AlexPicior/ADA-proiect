package services;

import models.ParkingSpot;
import models.ParkingZone;
import models.Reservation;
import models.User;

import java.util.List;
import java.util.Map;

public interface PersistenceService {
    void initialize();

    Map<String, ParkingZone> loadParkingZones();

    List<Reservation> loadReservations(Map<String, ParkingZone> parkingZones);

    User findUserByEmail(String email);

    void saveUser(User user);

    void syncParkingSpots(List<ParkingSpot> spots);

    void syncReservations(List<Reservation> reservations);
}