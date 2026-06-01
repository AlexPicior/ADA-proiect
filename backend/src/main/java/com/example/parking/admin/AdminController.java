package com.example.parking.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admins")
@CrossOrigin(origins = "*")
public class AdminController {
    @Autowired
    private AdminRepository repo;

    @GetMapping
    public List<Admin> getAll() {
        return repo.findAll();
    }

    @PostMapping
    public Admin add(@RequestBody Admin admin) {
        return repo.save(admin);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repo.deleteById(id);
    }
}
