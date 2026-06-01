package com.example.parking.sync;

import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
@CrossOrigin(origins = "*")
public class SyncController {
    // General endpoint for backend-to-backend sync
    @PostMapping
    public String receiveSync(@RequestBody Map<String, Object> payload) {
        // Here you would handle the sync logic (e.g., update users, reservations, etc.)
        System.out.println("[SYNC] Received sync payload: " + payload);
        return "Sync received";
    }
}
