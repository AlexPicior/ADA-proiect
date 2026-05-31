package models;

import java.util.HashMap;
import java.util.Map;


public class ParkingZone {
    private String zoneName;
    private double hourlyMultiplier;
    private String description;


    private final Map<String, ParkingSpot> spots;


    public ParkingZone(String zoneName, double hourlyMultiplier, String description) {
        this.zoneName = zoneName;
        this.hourlyMultiplier = hourlyMultiplier;
        this.description = description;
        this.spots = new HashMap<>();
    }

    public void addSpot(ParkingSpot spot) {
        this.spots.put(spot.getSpotId(), spot);
    }

    public ParkingSpot getSpot(String spotId) {
        return spots.get(spotId);
    }


    public String getZoneName() {
        return zoneName;
    }

    public double getHourlyMultiplier() {
        return hourlyMultiplier;
    }

    public Map<String, ParkingSpot> getSpots() {
        return spots;
    }
}
