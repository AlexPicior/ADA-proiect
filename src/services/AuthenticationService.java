package services;

import models.User;

public class AuthenticationService {
    private final PersistenceService persistenceService;

    public AuthenticationService() {
        this.persistenceService = PersistenceFactory.create();
        this.persistenceService.initialize();
    }

    public UserSession authenticate(String email, String password) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        if (normalizedEmail.isEmpty()) {
            throw new IllegalArgumentException("Introdu un email valid.");
        }

        String role = determineRole(normalizedEmail);
        String name = switch (role) {
            case "ADMIN" -> "Administrator";
            case "OWNER" -> "Parking Owner";
            default -> "Client";
        };

        User user = persistenceService.findUserByEmail(normalizedEmail);
        if (user == null) {
            user = new User("U1", name, normalizedEmail, password == null ? "" : password, true, 500);
            persistenceService.saveUser(user);
        }
        return new UserSession(user, role);
    }

    private String determineRole(String email) {
        if (email.startsWith("admin")) {
            return "ADMIN";
        }
        if (email.startsWith("owner")) {
            return "OWNER";
        }
        return "CLIENT";
    }
}