package com.example.parking.admin;

import com.example.parking.ParkingSpot;
import com.example.parking.ParkingSpotRepository;
import com.example.parking.notification.NotificationRepository;
import com.example.parking.reservation.ReservationRepository;
import com.example.parking.user.UserRepository;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/metrics")
@CrossOrigin(origins = "*")
public class AdminMetricsController {
    private final ParkingSpotRepository parkingSpotRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public AdminMetricsController(ParkingSpotRepository parkingSpotRepository,
                                  ReservationRepository reservationRepository,
                                  UserRepository userRepository,
                                  NotificationRepository notificationRepository) {
        this.parkingSpotRepository = parkingSpotRepository;
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public Map<String, Object> getOverview(@RequestAttribute("authSession") Object authSession) {
        List<ParkingSpot> spots = parkingSpotRepository.findAll();

        int totalCapacity = spots.stream().mapToInt(ParkingSpot::getCapacity).sum();
        int totalAvailable = spots.stream().mapToInt(ParkingSpot::getAvailableCount).sum();
        int totalOccupied = Math.max(0, totalCapacity - totalAvailable);

        Map<String, Object> result = new HashMap<>();
        result.put("totalParkingSpots", spots.size());
        result.put("totalCapacity", totalCapacity);
        result.put("totalAvailable", totalAvailable);
        result.put("totalOccupied", totalOccupied);
        result.put("occupancyRate", totalCapacity == 0 ? 0.0 : Math.round(((double) totalOccupied / totalCapacity) * 10000.0) / 100.0);
        result.put("totalReservations", reservationRepository.count());
        result.put("totalUsers", userRepository.count());
        result.put("totalNotifications", notificationRepository.count());

        return result;
    }
}