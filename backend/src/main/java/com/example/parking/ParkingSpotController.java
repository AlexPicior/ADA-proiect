package com.example.parking;

import com.example.parking.notification.NotificationService;
import com.example.parking.stream.StreamService;
import com.example.parking.user.AuthSessionService.SessionInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/parking-spots")
@CrossOrigin(origins = "*")
public class ParkingSpotController {
    @Autowired
    private ParkingSpotRepository repo;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private StreamService streamService;

    @GetMapping
    public List<ParkingSpot> getAll(@RequestAttribute("authSession") SessionInfo authSession) {
        List<ParkingSpot> spots = repo.findAll();
        for (ParkingSpot spot : spots) {
            boolean update = false;
            if (spot.getCapacity() <= 0) {
                spot.setCapacity(8);
                spot.setAvailableCount(8);
                update = true;
            }
            if (spot.getAvailableCount() < 0) {
                spot.setAvailableCount(0);
                update = true;
            }
            if (spot.getAvailableCount() > spot.getCapacity()) {
                spot.setAvailableCount(spot.getCapacity());
                update = true;
            }
            if (update) {
                repo.save(spot);
            }
        }
        return spots;
    }

    @PostMapping
    public ParkingSpot add(@RequestBody ParkingSpot spot,
                           @RequestAttribute("authSession") SessionInfo authSession) {
        if (!"ADMIN".equalsIgnoreCase(authSession.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        if (spot.getCapacity() <= 0) {
            spot.setCapacity(8);
        }
        if (spot.getAvailableCount() < 0) {
            spot.setAvailableCount(spot.getCapacity());
        }
        if (spot.getAvailableCount() == 0) {
            spot.setAvailableCount(spot.getCapacity());
        }
        ParkingSpot saved = repo.save(spot);
        streamService.publishGlobalRefresh("parking-spot-created");
        return saved;
    }

    @PutMapping("/{id}")
    public ParkingSpot update(@PathVariable Long id,
                               @RequestBody ParkingSpot updatedSpot,
                               @RequestAttribute("authSession") SessionInfo authSession) {
        if (!"ADMIN".equalsIgnoreCase(authSession.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        ParkingSpot current = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Spot not found"));

        boolean wasFull = current.getAvailableCount() <= 0;

        current.setSpotId(updatedSpot.getSpotId());
        current.setZone(updatedSpot.getZone());
        current.setLatitude(updatedSpot.getLatitude());
        current.setLongitude(updatedSpot.getLongitude());
        current.setHourlyRate(updatedSpot.getHourlyRate());

        int capacity = updatedSpot.getCapacity() > 0 ? updatedSpot.getCapacity() : current.getCapacity();
        current.setCapacity(capacity);

        int availableCount = updatedSpot.getAvailableCount();
        if (availableCount < 0) {
            availableCount = 0;
        }
        if (availableCount > capacity) {
            availableCount = capacity;
        }
        current.setAvailableCount(availableCount);

        ParkingSpot saved = repo.save(current);

        if (wasFull && saved.getAvailableCount() > 0) {
            notificationService.notifySpotAvailable(saved.getId(), saved.getSpotId());
        }

        streamService.publishGlobalRefresh("parking-spot-updated");

        return saved;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id,
                       @RequestAttribute("authSession") SessionInfo authSession) {
        if (!"ADMIN".equalsIgnoreCase(authSession.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        repo.deleteById(id);
        streamService.publishGlobalRefresh("parking-spot-deleted");
    }
}
