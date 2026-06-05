package com.example.parking;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/region")
@CrossOrigin(origins = "*")
public class RegionController {
    @Value("${region.name}")
    private String regionName;

    @GetMapping
    public Map<String, String> getRegion() {
        return Map.of("region", regionName);
    }
}
