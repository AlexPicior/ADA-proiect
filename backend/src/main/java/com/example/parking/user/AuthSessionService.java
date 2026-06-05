package com.example.parking.user;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Date;

@Service
public class AuthSessionService {
    private static final long SESSION_TTL_SECONDS = 12 * 60 * 60;

    @Value("${jwt.secret:change-me}")
    private String jwtSecret;

    public String createSession(User user) {
        Algorithm algorithm = Algorithm.HMAC256(jwtSecret);
        Instant now = Instant.now();
        return JWT.create()
                .withIssuer("parking-app")
                .withSubject(String.valueOf(user.getId()))
                .withClaim("email", user.getEmail())
                .withClaim("role", user.getRole())
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(now.plusSeconds(SESSION_TTL_SECONDS)))
                .sign(algorithm);
    }

    public SessionInfo requireAdmin(String authorizationHeader) {
        SessionInfo session = parseSession(authorizationHeader);
        if (!"ADMIN".equalsIgnoreCase(session.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        return session;
    }

    public SessionInfo parseSession(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing bearer token");
        }

        String token = authorizationHeader.substring("Bearer ".length()).trim();
        try {
            Algorithm algorithm = Algorithm.HMAC256(jwtSecret);
            JWTVerifier verifier = JWT.require(algorithm)
                    .withIssuer("parking-app")
                    .build();
            DecodedJWT jwt = verifier.verify(token);
            Long userId = Long.parseLong(jwt.getSubject());
            String email = jwt.getClaim("email").asString();
            String role = jwt.getClaim("role").asString();
            Instant expiresAt = jwt.getExpiresAt().toInstant();
            return new SessionInfo(userId, email, role, expiresAt);
        } catch (JWTVerificationException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired session token");
        }
    }

    public record SessionInfo(Long userId, String email, String role, Instant expiresAt) {
    }
}