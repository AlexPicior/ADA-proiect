package com.example.parking.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {
    @Autowired
    private UserRepository repo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthSessionService authSessionService;

    @PostConstruct
    public void initDefaultAccounts() {
        try {
            ensureOnlyDefaultAccounts();
        } catch (Exception ex) {
            System.err.println("[WARN] Could not initialise default accounts at startup: " + ex.getMessage());
        }
    }

    @GetMapping
    public List<Map<String, Object>> getAll(@RequestAttribute("authSession") com.example.parking.user.AuthSessionService.SessionInfo authSession) {
        if (!"ADMIN".equalsIgnoreCase(authSession.role())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Admin role required");
        }
        ensureOnlyDefaultAccounts();
        return repo.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> add(@RequestBody User user) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "Only default admin/user accounts are allowed."));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credentials) {
        String email = credentials.get("email");
        String password = credentials.get("password");
        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        if (!DefaultAccounts.isAllowedIdentity(email)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            ensureOnlyDefaultAccounts();
        } catch (Exception ex) {
            System.err.println("[WARN] Could not ensure default accounts during login: " + ex.getMessage());
        }

        String resolvedEmail = DefaultAccounts.resolveEmail(email);
        User user = repo.findByEmail(resolvedEmail);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Default account missing. Check DB connection."));
        }

        if (password == null || password.trim().isEmpty() || !passwordEncoder.matches(password, user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password."));
        }

        Map<String, Object> response = new HashMap<>(toResponse(user));
        response.put("token", authSessionService.createSession(user));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody User user) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "Registration is disabled. Use admin or user account."));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "Default accounts cannot be deleted."));
    }

    private Map<String, Object> toResponse(User user) {
        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername() != null ? user.getUsername() : "");
        result.put("email", user.getEmail() != null ? user.getEmail() : "");
        result.put("role", user.getRole() != null ? user.getRole() : "USER");
        return result;
    }

    private void ensureOnlyDefaultAccounts() {
        User admin = repo.findByEmail(DefaultAccounts.ADMIN_EMAIL);
        if (admin == null) {
            admin = new User();
            admin.setUsername(DefaultAccounts.ADMIN_USERNAME);
            admin.setEmail(DefaultAccounts.ADMIN_EMAIL);
            admin.setRole(DefaultAccounts.ADMIN_ROLE);
            admin.setPassword(passwordEncoder.encode("admin"));
            admin = repo.save(admin);
        }

        User regularUser = repo.findByEmail(DefaultAccounts.USER_EMAIL);
        if (regularUser == null) {
            regularUser = new User();
            regularUser.setUsername(DefaultAccounts.USER_USERNAME);
            regularUser.setEmail(DefaultAccounts.USER_EMAIL);
            regularUser.setRole(DefaultAccounts.USER_ROLE);
            regularUser.setPassword(passwordEncoder.encode("user"));
            regularUser = repo.save(regularUser);
        }

        Long adminId = admin.getId();
        Long userId = regularUser.getId();
        List<User> users = repo.findAll();
        for (User candidate : users) {
            boolean keep = Objects.equals(candidate.getId(), adminId) || Objects.equals(candidate.getId(), userId);
            if (!keep) {
                repo.deleteById(candidate.getId());
            }
        }
    }
}
