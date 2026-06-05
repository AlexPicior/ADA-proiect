package com.example.parking.notification;

import com.example.parking.ParkingSpotRepository;
import com.example.parking.stream.StreamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
public class NotificationController {
    @Autowired
    private NotificationRepository repo;

    @Autowired
    private SpotAvailabilityWatchRepository watchRepo;

    @Autowired
    private ParkingSpotRepository spotRepo;

    @Autowired
    private StreamService streamService;

    @GetMapping
    public List<Notification> getAll() {
        return repo.findAll();
    }

    @GetMapping("/user/{userId}")
    public List<Notification> getByUser(@PathVariable Long userId) {
        return repo.findByUserId(userId);
    }

    @PostMapping
    public Notification add(@RequestBody Notification notification) {
        Notification saved = repo.save(notification);
        streamService.publishUserRefresh(saved.getUserId(), "notification-created");
        return saved;
    }

    @PostMapping("/watch")
    public SpotAvailabilityWatch watchSpot(@RequestBody Map<String, Long> payload) {
        Long userId = payload.get("userId");
        Long parkingSpotId = payload.get("parkingSpotId");

        if (userId == null || parkingSpotId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId and parkingSpotId are required.");
        }

        if (!spotRepo.existsById(parkingSpotId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Spot not found.");
        }

        if (watchRepo.existsByUserIdAndParkingSpotIdAndActiveTrue(userId, parkingSpotId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already watching this spot.");
        }

        SpotAvailabilityWatch watch = new SpotAvailabilityWatch();
        watch.setUserId(userId);
        watch.setParkingSpotId(parkingSpotId);
        watch.setCreatedAt(LocalDateTime.now());
        watch.setActive(true);
        SpotAvailabilityWatch saved = watchRepo.save(watch);
        streamService.publishUserRefresh(userId, "watch-created");
        return saved;
    }

    @GetMapping("/watch/user/{userId}")
    public List<SpotAvailabilityWatch> getActiveWatchesByUser(@PathVariable Long userId) {
        return watchRepo.findByUserIdAndActiveTrue(userId);
    }

    @DeleteMapping("/watch/user/{userId}/spot/{parkingSpotId}")
    public void unwatchSpot(@PathVariable Long userId, @PathVariable Long parkingSpotId) {
        List<SpotAvailabilityWatch> watches = watchRepo.findByUserIdAndActiveTrue(userId);
        for (SpotAvailabilityWatch watch : watches) {
            if (parkingSpotId.equals(watch.getParkingSpotId())) {
                watch.setActive(false);
            }
        }
        watchRepo.saveAll(watches);
        streamService.publishUserRefresh(userId, "watch-updated");
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        Notification notification = repo.findById(id).orElse(null);
        repo.deleteById(id);
        if (notification != null) {
            streamService.publishUserRefresh(notification.getUserId(), "notification-deleted");
        }
    }
}
