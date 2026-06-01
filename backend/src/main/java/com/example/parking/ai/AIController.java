package com.example.parking.ai;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "*")
public class AIController {
    @Autowired
    private AIService aiService;

    @GetMapping("/recommend")
    public Map<String, Object> recommend(@RequestParam String zone, @RequestParam double lat, @RequestParam double lng) {
        return aiService.predictBestSpot(zone, lat, lng);
    }
}
