package com.example.parking.alert;

import jakarta.persistence.*;

@Entity
@Table(name = "availability_alerts")
public class AvailabilityAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long parkingSpotId;
    private int thresholdAvailable = 1;
    private boolean active = true;

    public AvailabilityAlert() {}

    public AvailabilityAlert(Long userId, Long parkingSpotId) {
        this.userId = userId;
        this.parkingSpotId = parkingSpotId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getParkingSpotId() { return parkingSpotId; }
    public void setParkingSpotId(Long parkingSpotId) { this.parkingSpotId = parkingSpotId; }
    public int getThresholdAvailable() { return thresholdAvailable; }
    public void setThresholdAvailable(int thresholdAvailable) { this.thresholdAvailable = thresholdAvailable; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
