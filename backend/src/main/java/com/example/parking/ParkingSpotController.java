package com.example.parking;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parking-spots")
@CrossOrigin(origins = "*")
public class ParkingSpotController {
    @Autowired
    private ParkingSpotRepository repo;

    @GetMapping
    public List<ParkingSpot> getAll() {
        List<ParkingSpot> spots = repo.findAll();
        for (ParkingSpot spot : spots) {
            boolean update = false;
            if (spot.getCapacity() <= 0) {
                spot.setCapacity(8);
                spot.setAvailableCount(8);
                update = true;
            }
            if (spot.getAvailableCount() < 0) {
                spot.setAvailableCount(0);
                update = true;
            }
            if (spot.getAvailableCount() > spot.getCapacity()) {
                spot.setAvailableCount(spot.getCapacity());
                update = true;
            }
            if (update) {
                repo.save(spot);
            }
        }
        return spots;
    }

    @PostMapping
    public ParkingSpot add(@RequestBody ParkingSpot spot) {
        if (spot.getCapacity() <= 0) {
            spot.setCapacity(8);
        }
        if (spot.getAvailableCount() < 0) {
            spot.setAvailableCount(spot.getCapacity());
        }
        if (spot.getAvailableCount() == 0) {
            spot.setAvailableCount(spot.getCapacity());
        }
        return repo.save(spot);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repo.deleteById(id);
    }
}
