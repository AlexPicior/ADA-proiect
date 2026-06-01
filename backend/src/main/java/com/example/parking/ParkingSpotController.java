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
        return repo.findAll();
    }

    @PostMapping
    public ParkingSpot add(@RequestBody ParkingSpot spot) {
        return repo.save(spot);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repo.deleteById(id);
    }
}
