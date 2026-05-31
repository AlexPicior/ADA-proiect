package services;

import models.ParkingSpot;
import models.ParkingZone;
import models.Reservation;
import models.User;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public class ParkingManagementService {
    private final CalendarService calendarService;

    public ParkingManagementService() {
        this.calendarService = new CalendarService();
    }

    public Reservation createReservation(User user, Map<String, ParkingZone> parkingZones, String spotId,
                                         LocalDateTime start, LocalDateTime end) throws Exception {
        ParkingSpot spot = findSpotById(parkingZones, spotId);
        if (spot == null) {
            throw new IllegalArgumentException("Locul nu a fost găsit.");
        }
        return createReservation(user, spot, start, end);
    }

    public Reservation createReservation(User user, ParkingSpot spot, LocalDateTime start,
                                         LocalDateTime end) throws Exception {
        if (spot == null) {
            throw new IllegalArgumentException("Locul nu a fost găsit.");
        }
        if (spot.isReserved()) {
            throw new IllegalStateException("Locul este deja rezervat.");
        }

        double minimumMinutes = ParkingDataUtil.getDoubleProperty("MIN_RESERVATION_MINUTES");
        calendarService.validate(start, end, minimumMinutes);

        Reservation reservation = new Reservation(
                UUID.randomUUID().toString().substring(0, 5),
                user,
                spot,
                start,
                end
        );

        spot.setReserved(true);
        user.addReservation(reservation);
        calendarService.createReminder(reservation);
        calendarService.addToSystemCalendar(reservation);
        return reservation;
    }

    public ParkingSpot findSpotById(Map<String, ParkingZone> parkingZones, String spotId) {
        for (ParkingZone zone : parkingZones.values()) {
            ParkingSpot spot = zone.getSpot(spotId);
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }
}