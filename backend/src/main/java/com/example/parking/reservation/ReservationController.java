package com.example.parking.reservation;

import com.example.parking.ParkingSpot;
import com.example.parking.ParkingSpotRepository;
import com.example.parking.notification.Notification;
import com.example.parking.notification.NotificationRepository;
import com.example.parking.notification.NotificationService;
import com.example.parking.stream.StreamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin(origins = "*")
public class ReservationController {
    @Autowired
    private ReservationRepository repo;

    @Autowired
    private ParkingSpotRepository spotRepo;

    @Autowired
    private NotificationRepository notificationRepo;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private StreamService streamService;

    @GetMapping
    public List<Reservation> getAll(@RequestParam(required = false) Long userId) {
        if (userId != null) {
            return repo.findByUserId(userId);
        }
        return repo.findAll();
    }

    @PostMapping
    @Transactional
    public Reservation add(@RequestBody Reservation reservation) {
        ParkingSpot spot = spotRepo.findById(reservation.getParkingSpotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Spot not found"));

        if (spot.getAvailableCount() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Spot is no longer available.");
        }

        Reservation saved = repo.save(reservation);
        spot.setAvailableCount(spot.getAvailableCount() - 1);
        spotRepo.save(spot);

        Notification notification = new Notification();
        notification.setUserId(reservation.getUserId());
        notification.setMessage(String.format("Reservation confirmed for %s from %s to %s.",
                spot.getSpotId(), reservation.getStartTime(), reservation.getEndTime()));
        notification.setTimestamp(LocalDateTime.now());
        notification.setRead(false);
        notificationRepo.save(notification);

        streamService.publishUserRefresh(reservation.getUserId(), "reservation-created");
        streamService.publishGlobalRefresh("parking-updated");

        return saved;
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void delete(@PathVariable Long id) {
        Reservation reservation = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));

        ParkingSpot spot = spotRepo.findById(reservation.getParkingSpotId())
                .orElse(null);

        if (spot != null) {
            boolean wasFull = spot.getAvailableCount() <= 0;
            int newAvailable = Math.min(spot.getCapacity(), spot.getAvailableCount() + 1);
            spot.setAvailableCount(newAvailable);
            spotRepo.save(spot);

            if (wasFull && newAvailable > 0) {
                notificationService.notifySpotAvailable(spot.getId(), spot.getSpotId());
            }
        }

        repo.deleteById(id);
        streamService.publishUserRefresh(reservation.getUserId(), "reservation-canceled");
        streamService.publishGlobalRefresh("parking-updated");
    }
}
