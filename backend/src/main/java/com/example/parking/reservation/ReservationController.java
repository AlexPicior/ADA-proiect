package com.example.parking.reservation;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin(origins = "*")
public class ReservationController {
    @Autowired
    private ReservationRepository repo;

    @GetMapping
    public List<Reservation> getAll(@RequestParam(required = false) Long userId) {
        if (userId != null) {
            return repo.findByUserId(userId);
        }
        return repo.findAll();
    }

    @PostMapping
    public Reservation add(@RequestBody Reservation reservation) {
        return repo.save(reservation);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repo.deleteById(id);
    }
}
