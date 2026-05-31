package models;

import java.time.LocalDateTime;
import java.time.Duration;

public class Reservation {
    private String id;
    private User user;
    private ParkingSpot spot;
    private LocalDateTime start, end;

    public Reservation(String id, User user, ParkingSpot spot, LocalDateTime start, LocalDateTime end) {
        this.id = id;
        this.user = user;
        this.spot = spot;
        this.start = start;
        this.end = end;
    }

    public String getId() { return id; }
    public User getUser() { return user; }
    public ParkingSpot getSpot() { return spot; }


    public LocalDateTime getStartTime() { return start; }
    public LocalDateTime getEndTime() { return end; }

    public double calculateDurationHours() {
        return Duration.between(start, end).toMinutes() / 60.0;
    }

    @Override
    public String toString() {
        return "Rezervare: " + spot.getSpotId() + " la " + start.toLocalTime();
    }
}