package com.example.parking.admin;

import com.example.parking.ParkingSpot;
import com.example.parking.ParkingSpotRepository;
import com.example.parking.notification.NotificationRepository;
import com.example.parking.reservation.ReservationRepository;
import com.example.parking.user.AuthSessionService;
import com.example.parking.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/metrics")
@CrossOrigin(origins = "*")
public class AdminMetricsController {
    @Autowired
    private ParkingSpotRepository parkingSpotRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private AuthSessionService authSessionService;

    @GetMapping
    public Map<String, Object> getOverview(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authSessionService.requireAdmin(authorization);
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