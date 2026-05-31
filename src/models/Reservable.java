package models;

import java.time.LocalDateTime;

public interface Reservable {
    boolean isAvailable(LocalDateTime start, LocalDateTime end);
    double calculateDurationHours();
}
