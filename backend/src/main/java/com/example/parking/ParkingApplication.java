package com.example.parking;

import com.example.parking.ParkingSpot;
import com.example.parking.ParkingSpotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;
import jakarta.annotation.PostConstruct;

import java.util.List;

@SpringBootApplication
public class ParkingApplication {
    @Value("${region.name}")
    private String regionName;

    @Autowired
    private ParkingSpotRepository parkingSpotRepository;

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    public static void main(String[] args) {
        SpringApplication.run(ParkingApplication.class, args);
    }

    @PostConstruct
    public void initData() {
        System.out.println("[INFO] Starting backend for region: " + regionName);
        if (parkingSpotRepository.count() == 0) {
            ParkingSpot spot1 = new ParkingSpot();
            spot1.setSpotId("A1");
            spot1.setZone("Central");
            spot1.setLatitude(44.4268);
            spot1.setLongitude(26.1025);
            spot1.setHourlyRate(8.5);
            spot1.setCapacity(10);
            spot1.setAvailableCount(4);

            ParkingSpot spot2 = new ParkingSpot();
            spot2.setSpotId("B2");
            spot2.setZone("North");
            spot2.setLatitude(44.4500);
            spot2.setLongitude(26.1000);
            spot2.setHourlyRate(6.0);
            spot2.setCapacity(8);
            spot2.setAvailableCount(2);

            ParkingSpot spot3 = new ParkingSpot();
            spot3.setSpotId("C3");
            spot3.setZone("East");
            spot3.setLatitude(44.4200);
            spot3.setLongitude(26.1200);
            spot3.setHourlyRate(7.0);
            spot3.setCapacity(12);
            spot3.setAvailableCount(9);

            parkingSpotRepository.saveAll(List.of(spot1, spot2, spot3));
            System.out.println("[INFO] Seeded default parking spots.");
        }
    }
}
