package com.example.parking.alert;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AvailabilityAlertRepository extends JpaRepository<AvailabilityAlert, Long> {
    List<AvailabilityAlert> findByUserId(Long userId);
    List<AvailabilityAlert> findByParkingSpotIdAndActive(Long parkingSpotId, boolean active);
}
