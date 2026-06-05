package com.example.parking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;

public interface ParkingSpotRepository extends JpaRepository<ParkingSpot, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ParkingSpot p WHERE p.id = :id")
    ParkingSpot findByIdForUpdate(@Param("id") Long id);

    List<ParkingSpot> findByZoneIgnoreCaseAndAvailableCountGreaterThan(String zone, int availableCount);
    List<ParkingSpot> findByAvailableCountGreaterThan(int availableCount);
}
