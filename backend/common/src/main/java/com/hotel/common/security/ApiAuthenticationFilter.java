package com.hotel.common.security;

import tools.jackson.databind.ObjectMapper;
import com.hotel.common.ApiError;
import com.hotel.common.Identity;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

final class ApiAuthenticationFilter extends OncePerRequestFilter {
    private final Identity identity;
    private final ObjectMapper json;

    ApiAuthenticationFilter(Identity identity, ObjectMapper json) {
        this.identity = identity;
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        try {
            if (path.startsWith("/internal/") || path.startsWith("/api/auth/internal/")) {
                identity.internal(request.getHeader("X-Internal-Key"));
                authenticate("internal", "INTERNAL");
            } else if (requiresUser(path) && request.getHeader("Authorization") != null) {
                var actor = identity.actor(request.getHeader("Authorization"));
                authenticate(actor, actor.role().name());
            }
        } catch (ApiError failure) {
            writeError(response, json, failure);
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean requiresUser(String path) {
        return path.equals("/api/auth/password") || path.equals("/api/auth/staff") || path.startsWith("/api/auth/staff/")
            || path.startsWith("/api/rooms/admin/")
            || path.equals("/api/bookings") || path.startsWith("/api/bookings/")
            || path.equals("/api/notifications") || path.startsWith("/api/notifications/");
    }

    private static void authenticate(Object principal, String role) {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
            principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }

    static void writeError(HttpServletResponse response, ObjectMapper json, ApiError error) throws IOException {
        response.setStatus(error.status());
        response.setContentType("application/json");
        json.writeValue(response.getOutputStream(), error.body());
    }
}
