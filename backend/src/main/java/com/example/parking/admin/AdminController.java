package com.example.parking.admin;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admins")
@CrossOrigin(origins = "*")
public class AdminController {
    private final AdminRepository repo;

    public AdminController(AdminRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Admin> getAll(@RequestAttribute("authSession") Object authSession) {
        return repo.findAll();
    }

    @PostMapping
    public Admin add(@RequestAttribute("authSession") Object authSession,
                     @RequestBody Admin admin) {
        return repo.save(admin);
    }

    @DeleteMapping("/{id}")
    public void delete(@RequestAttribute("authSession") Object authSession,
                       @PathVariable Long id) {
        repo.deleteById(id);
    }
}
