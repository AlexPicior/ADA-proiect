package services;

import models.Reservation;
import java.time.LocalDateTime;
import java.time.Duration;

public class CalendarService {

    public void validate(LocalDateTime start, LocalDateTime end, double minMinutes) throws Exception {
        if (end.isBefore(start)) throw new Exception("Ora de sfârșit este invalidă.");
        if (start.isBefore(LocalDateTime.now())) throw new Exception("Nu poți rezerva în trecut.");
        if (Duration.between(start, end).toMinutes() < minMinutes) {
            throw new Exception("Durata minimă este de " + minMinutes + " minute.");
        }
    }

    public void createReminder(Reservation res) {
        System.out.println("[REMINDER] Notificare setată pentru locul: " + res.getSpot().getSpotId());
    }

    public void addToSystemCalendar(Reservation res) {
        System.out.println("[CALENDAR] Rezervare adăugată pentru: " + res.getStartTime());
    }
}