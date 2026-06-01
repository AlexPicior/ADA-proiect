package com.example.parking;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import jakarta.annotation.PostConstruct;

@SpringBootApplication
public class ParkingApplication {
    @Value("${region.name}")
    private String regionName;

    public static void main(String[] args) {
        SpringApplication.run(ParkingApplication.class, args);
    }

    @PostConstruct
    public void logRegion() {
        System.out.println("[INFO] Starting backend for region: " + regionName);
    }
}
