package com.example.parking.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpotAvailabilityWatchRepository extends JpaRepository<SpotAvailabilityWatch, Long> {
    boolean existsByUserIdAndParkingSpotIdAndActiveTrue(Long userId, Long parkingSpotId);
    List<SpotAvailabilityWatch> findByUserIdAndActiveTrue(Long userId);
    List<SpotAvailabilityWatch> findByParkingSpotIdAndActiveTrue(Long parkingSpotId);
}