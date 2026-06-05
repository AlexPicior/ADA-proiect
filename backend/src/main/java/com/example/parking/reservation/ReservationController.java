package com.example.parking.reservation;

import com.example.parking.ParkingSpot;
import com.example.parking.ParkingSpotRepository;
import com.example.parking.notification.Notification;
import com.example.parking.notification.NotificationRepository;
import com.example.parking.notification.NotificationService;
import com.example.parking.stream.StreamService;
import com.example.parking.user.AuthSessionService.SessionInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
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
    public List<Reservation> getAll(@RequestParam(required = false) Long userId,
                                    @RequestAttribute("authSession") SessionInfo authSession) {
        if (userId == null) {
            userId = authSession.userId();
        }
        if (!"ADMIN".equalsIgnoreCase(authSession.role()) && !authSession.userId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return repo.findByUserId(userId);
    }

    @PostMapping
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation add(@RequestBody Reservation reservation,
                            @RequestAttribute("authSession") SessionInfo authSession) {
        reservation.setUserId(authSession.userId());

        ParkingSpot spot = spotRepo.findByIdForUpdate(reservation.getParkingSpotId());
        if (spot == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Spot not found");
        }

        if (spot.getAvailableCount() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Spot is no longer available.");
        }

        spot.setAvailableCount(spot.getAvailableCount() - 1);
        spotRepo.save(spot);
        Reservation saved = repo.save(reservation);

        Notification notification = new Notification();
        notification.setUserId(authSession.userId());
        notification.setMessage(String.format("Reservation confirmed for %s from %s to %s.",
                spot.getSpotId(), reservation.getStartTime(), reservation.getEndTime()));
        notification.setTimestamp(LocalDateTime.now());
        notification.setRead(false);
        notificationRepo.save(notification);

        streamService.publishUserRefresh(authSession.userId(), "reservation-created");
        streamService.publishGlobalRefresh("parking-updated");

        return saved;
    }

    @DeleteMapping("/{id}")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(@PathVariable Long id,
                       @RequestAttribute("authSession") SessionInfo authSession) {
        Reservation reservation = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));

        if (!"ADMIN".equalsIgnoreCase(authSession.role()) && !reservation.getUserId().equals(authSession.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        ParkingSpot spot = spotRepo.findByIdForUpdate(reservation.getParkingSpotId());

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
