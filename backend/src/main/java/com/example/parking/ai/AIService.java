package com.example.parking.ai;

import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AIService {
    // Mock AI prediction: returns a random available spotId and a confidence score
    public Map<String, Object> predictBestSpot(String zone, double latitude, double longitude) {
        Map<String, Object> result = new HashMap<>();
        result.put("recommendedSpotId", "SPOT-" + (new Random().nextInt(100) + 1));
        result.put("confidence", Math.round((0.7 + Math.random() * 0.3) * 100.0) / 100.0);
        result.put("zone", zone);
        result.put("lat", latitude);
        result.put("lng", longitude);
        return result;
    }
}
