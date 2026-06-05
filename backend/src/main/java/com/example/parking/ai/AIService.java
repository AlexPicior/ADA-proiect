package com.example.parking.ai;

import com.example.parking.ParkingSpot;
import com.example.parking.ParkingSpotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AIService {
    @Autowired
    private ParkingSpotRepository parkingSpotRepository;

    public Map<String, Object> predictBestSpot(String zone, double latitude, double longitude) {
        List<ParkingSpot> candidates = null;
        if (zone != null && !zone.trim().isEmpty()) {
            candidates = parkingSpotRepository.findByZoneIgnoreCaseAndAvailableCountGreaterThan(zone, 0);
        }
        if (candidates == null || candidates.isEmpty()) {
            candidates = parkingSpotRepository.findByAvailableCountGreaterThan(0);
        }

        if (candidates.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("recommendedSpotId", null);
            result.put("confidence", 0.0);
            result.put("zone", zone);
            result.put("lat", latitude);
            result.put("lng", longitude);
            result.put("message", "No available parking spots found.");
            return result;
        }

        Optional<ParkingSpot> best = candidates.stream()
                .min(Comparator.comparingDouble(spot -> distanceSquared(spot.getLatitude(), spot.getLongitude(), latitude, longitude)));

        ParkingSpot spot = best.orElse(candidates.get(0));
        double distanceMeters = Math.sqrt(distanceSquared(spot.getLatitude(), spot.getLongitude(), latitude, longitude)) * 111000;
        double availabilityRatio = spot.getCapacity() > 0 ? spot.getAvailableCount() / (double) spot.getCapacity() : 0.5;
        double confidence = 0.6 + Math.min(0.3, availabilityRatio * 0.3) + Math.min(0.1, Math.max(0, 1.0 - distanceMeters / 2000.0) * 0.1);
        confidence = Math.min(0.98, Math.max(0.62, confidence));

        Map<String, Object> result = new HashMap<>();
        result.put("recommendedSpotId", spot.getSpotId());
        result.put("confidence", Math.round(confidence * 100.0) / 100.0);
        result.put("zone", spot.getZone());
        result.put("lat", spot.getLatitude());
        result.put("lng", spot.getLongitude());
        result.put("availableCount", spot.getAvailableCount());
        result.put("capacity", spot.getCapacity());
        result.put("distanceMeters", Math.round(distanceMeters));
        return result;
    }

    private double distanceSquared(double lat1, double lng1, double lat2, double lng2) {
        double latDiff = lat1 - lat2;
        double lngDiff = lng1 - lng2;
        return latDiff * latDiff + lngDiff * lngDiff;
    }
}
