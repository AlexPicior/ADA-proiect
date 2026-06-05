package com.example.parking.user;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthSessionService {
    private static final long SESSION_TTL_SECONDS = 12 * 60 * 60;
    private final Map<String, SessionInfo> sessions = new ConcurrentHashMap<>();

    public String createSession(User user) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, new SessionInfo(user.getId(), user.getEmail(), user.getRole(), Instant.now().plusSeconds(SESSION_TTL_SECONDS)));
        return token;
    }

    public SessionInfo requireAdmin(String authorizationHeader) {
        SessionInfo session = requireValidSession(authorizationHeader);
        if (!"ADMIN".equalsIgnoreCase(session.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        return session;
    }

    private SessionInfo requireValidSession(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing bearer token");
        }

        String token = authorizationHeader.substring("Bearer ".length()).trim();
        SessionInfo session = sessions.get(token);
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid session token");
        }

        if (session.expiresAt().isBefore(Instant.now())) {
            sessions.remove(token);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session expired");
        }

        return session;
    }

    public record SessionInfo(Long userId, String email, String role, Instant expiresAt) {
    }
}