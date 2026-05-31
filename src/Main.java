package main; // sau pachetul tău corespunzător

import models.*;
import services.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Main {
    private static final AuthenticationService authenticationService = new AuthenticationService();
    private static final ParkingCatalogService parkingCatalogService = new ParkingCatalogService();
    private static final ParkingManagementService parkingManagementService = new ParkingManagementService();
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    public static void main(String[] args) {
        try {
            parkingCatalogService.initialize();

            UserSession session = authenticationService.authenticate("paula@uni.ro", "parola123");
            User currentUser = session.getUser();

            System.out.println("Park Your Way");
            System.out.println("Bine ai venit, " + currentUser.getName());

            // 3. Bucla Meniului
            boolean running = true;
            while (running) {
                printMenu();
                String choice = scanner.nextLine();

                switch (choice) {
                    case "1" -> viewSpots();
                    case "2" -> makeReservation(currentUser);
                    case "3" -> viewHistory(currentUser);
                    case "4" -> {
                        exitApp();
                        running = false;
                    }
                    default -> System.out.println("❌ Opțiune invalidă!");
                }
            }
        } catch (Exception e) {
            System.err.println("💥 Eroare: " + e.getMessage());
        }
    }

    private static void printMenu() {
        System.out.println("\n--- MENIU ---");
        System.out.println("1. Vizualizare Locuri");
        System.out.println("2. Rezervare Nouă");
        System.out.println("3. Istoric Rezervări");
        System.out.println("4. Ieșire");
        System.out.print("Alegere: ");
    }

    private static void viewSpots() {
        parkingCatalogService.getParkingZones().values().forEach(zone -> {
            System.out.println("\n📍 Zona: " + zone.getZoneName());
            zone.getSpots().values().forEach(s -> System.out.println("  🌸 " + s));
        });
    }

    private static void makeReservation(User user) {
        try {
            System.out.print("ID Loc (ex: T001): ");
            String id = scanner.nextLine();
            System.out.print("Start (dd-MM-yyyy HH:mm): ");
            LocalDateTime start = LocalDateTime.parse(scanner.nextLine(), DATE_TIME_FORMATTER);
            System.out.print("Sfârșit (dd-MM-yyyy HH:mm): ");
            LocalDateTime end = LocalDateTime.parse(scanner.nextLine(), DATE_TIME_FORMATTER);
            Reservation reservation = parkingManagementService.createReservation(
                    user,
                    parkingCatalogService.getParkingZones(),
                    id,
                    start,
                    end
            );
            parkingCatalogService.addReservation(reservation);
            System.out.println("✅ Rezervare creată cu succes pentru " + reservation.getSpot().getSpotId());
        } catch (Exception e) {
            System.out.println("⚠️ Date invalide: " + e.getMessage());
        }
    }

    private static void viewHistory(User user) {
        System.out.println("\n--- ISTORICUL TĂU ---");
        if (user.getReservationHistory().isEmpty()) {
            System.out.println("Încă nu ai nicio rezervare magică.");
        } else {
            user.getReservationHistory().forEach(System.out::println);
        }
    }

    private static void exitApp() {
        System.out.println("Date salvate. Pa-pa!");
    }
}