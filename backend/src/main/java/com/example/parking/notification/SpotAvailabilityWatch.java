package com.example.parking.notification;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class SpotAvailabilityWatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long parkingSpotId;
    private LocalDateTime createdAt;
    private boolean active;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getParkingSpotId() { return parkingSpotId; }
    public void setParkingSpotId(Long parkingSpotId) { this.parkingSpotId = parkingSpotId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}