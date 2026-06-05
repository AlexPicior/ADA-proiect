package com.example.parking.notification;

import com.example.parking.stream.StreamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {
    @Autowired
    private NotificationRepository notificationRepo;

    @Autowired
    private SpotAvailabilityWatchRepository watchRepo;

    @Autowired
    private StreamService streamService;

    @Transactional
    public void notifySpotAvailable(Long parkingSpotId, String spotLabel) {
        List<SpotAvailabilityWatch> activeWatches = watchRepo.findByParkingSpotIdAndActiveTrue(parkingSpotId);
        if (activeWatches.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        for (SpotAvailabilityWatch watch : activeWatches) {
            Notification notification = new Notification();
            notification.setUserId(watch.getUserId());
            notification.setMessage(String.format("Spot %s is now available.", spotLabel));
            notification.setTimestamp(now);
            notification.setRead(false);
            notificationRepo.save(notification);
            streamService.publishUserRefresh(watch.getUserId(), "watched-spot-available");

            watch.setActive(false);
        }

        watchRepo.saveAll(activeWatches);
        streamService.publishGlobalRefresh("parking-updated");
    }
}