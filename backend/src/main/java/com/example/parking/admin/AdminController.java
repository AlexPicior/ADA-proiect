package com.example.parking.admin;

import com.example.parking.user.AuthSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admins")
@CrossOrigin(origins = "*")
public class AdminController {
    @Autowired
    private AdminRepository repo;

    @Autowired
    private AuthSessionService authSessionService;

    @GetMapping
    public List<Admin> getAll(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authSessionService.requireAdmin(authorization);
        return repo.findAll();
    }

    @PostMapping
    public Admin add(@RequestHeader(value = "Authorization", required = false) String authorization,
                     @RequestBody Admin admin) {
        authSessionService.requireAdmin(authorization);
        return repo.save(admin);
    }

    @DeleteMapping("/{id}")
    public void delete(@RequestHeader(value = "Authorization", required = false) String authorization,
                       @PathVariable Long id) {
        authSessionService.requireAdmin(authorization);
        repo.deleteById(id);
    }
}
