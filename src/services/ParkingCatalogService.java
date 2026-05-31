package services;

import models.ParkingSpot;
import models.ParkingZone;
import models.Reservation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ParkingCatalogService {
    private final Map<String, ParkingZone> parkingZones = new LinkedHashMap<>();
    private final List<Reservation> activeReservations = new ArrayList<>();
    private final PersistenceService persistenceService = PersistenceFactory.create();
    private boolean initialized;

    public void initialize() {
        if (initialized) {
            return;
        }

        persistenceService.initialize();
        parkingZones.putAll(persistenceService.loadParkingZones());
        activeReservations.addAll(persistenceService.loadReservations(parkingZones));
        initialized = true;
    }

    public List<ParkingSpot> getAllSpots() {
        List<ParkingSpot> spots = new ArrayList<>();
        for (ParkingZone zone : parkingZones.values()) {
            spots.addAll(zone.getSpots().values());
        }
        return spots;
    }

    public List<Reservation> getReservations() {
        return new ArrayList<>(activeReservations);
    }

    public Map<String, ParkingZone> getParkingZones() {
        return parkingZones;
    }

    public ParkingSpot addSpot(String spotId, String zoneName, double hourlyRate) {
        String normalizedSpotId = spotId == null ? "" : spotId.trim();
        String normalizedZoneName = zoneName == null ? "" : zoneName.trim().toUpperCase();
        if (normalizedSpotId.isEmpty() || normalizedZoneName.isEmpty()) {
            throw new IllegalArgumentException("ID-ul și zona sunt obligatorii.");
        }

        ParkingZone zone = parkingZones.computeIfAbsent(
                normalizedZoneName,
                key -> new ParkingZone(key, 1.0, "Zona " + key)
        );

        ParkingSpot spot = new ParkingSpot(normalizedSpotId, normalizedZoneName, hourlyRate);
        zone.addSpot(spot);
        syncPersistence();
        return spot;
    }

    public void removeSpot(ParkingSpot spot) {
        if (spot == null) {
            return;
        }

        ParkingZone zone = parkingZones.get(spot.getZone());
        if (zone != null) {
            zone.getSpots().remove(spot.getSpotId());
        }
        activeReservations.removeIf(reservation -> reservation.getSpot().getSpotId().equals(spot.getSpotId()));
        syncPersistence();
    }

    public void addReservation(Reservation reservation) {
        if (reservation != null) {
            activeReservations.add(reservation);
            syncPersistence();
        }
    }

    public void cancelReservation(Reservation reservation) {
        if (reservation == null) {
            return;
        }

        reservation.getSpot().setReserved(false);
        activeReservations.remove(reservation);
        syncPersistence();
    }

    private void syncPersistence() {
        persistenceService.syncParkingSpots(getAllSpots());
        persistenceService.syncReservations(getReservations());
    }
}