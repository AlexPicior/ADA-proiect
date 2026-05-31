package services;

import models.User;

public class UserSession {
    private final User user;
    private final String role;

    public UserSession(User user, String role) {
        this.user = user;
        this.role = role;
    }

    public User getUser() {
        return user;
    }

    public String getRole() {
        return role;
    }
}