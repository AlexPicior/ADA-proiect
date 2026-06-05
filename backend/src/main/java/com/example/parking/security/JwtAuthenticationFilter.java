package com.example.parking.security;

import com.example.parking.user.AuthSessionService;
import com.example.parking.user.AuthSessionService.SessionInfo;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
@Order(1)
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final AuthSessionService authSessionService;

    public JwtAuthenticationFilter(AuthSessionService authSessionService) {
        this.authSessionService = authSessionService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/api/users/login") || path.equals("/api/users/register");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Missing bearer token");
            return;
        }

        SessionInfo session;
        try {
            session = authSessionService.parseSession(authorizationHeader);
        } catch (ResponseStatusException ex) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), ex.getReason());
            return;
        }

        if (requiresAdmin(request) && !"ADMIN".equalsIgnoreCase(session.role())) {
            response.sendError(HttpStatus.FORBIDDEN.value(), "Admin role required");
            return;
        }

        request.setAttribute("authSession", session);
        filterChain.doFilter(request, response);
    }

    private boolean requiresAdmin(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if (path.startsWith("/api/admin") || path.startsWith("/api/admins") || path.startsWith("/api/sync")) {
            return true;
        }
        if ("/api/users".equals(path) && "GET".equals(method)) {
            return true;
        }
        if (path.startsWith("/api/parking-spots") && !"GET".equals(method)) {
            return true;
        }
        return false;
    }
}
