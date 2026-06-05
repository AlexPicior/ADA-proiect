package com.example.parking.alert;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@CrossOrigin(origins = "*")
public class AvailabilityAlertController {
    @Autowired
    private AvailabilityAlertRepository repo;

    @GetMapping("/user/{userId}")
    public List<AvailabilityAlert> getUserAlerts(@PathVariable Long userId) {
        return repo.findByUserId(userId);
    }

    @PostMapping
    public AvailabilityAlert subscribe(@RequestBody AvailabilityAlert alert) {
        return repo.save(alert);
    }

    @DeleteMapping("/{id}")
    public void unsubscribe(@PathVariable Long id) {
        repo.deleteById(id);
    }
}
