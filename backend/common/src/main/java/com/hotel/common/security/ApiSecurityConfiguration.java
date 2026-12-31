package com.hotel.common.security;

import com.hotel.common.enums.ErrorMessage;
import tools.jackson.databind.ObjectMapper;
import com.hotel.common.ApiError;
import com.hotel.common.Identity;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
public class ApiSecurityConfiguration {
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, Identity identity, ObjectMapper json) throws Exception {
        // Every protected endpoint uses bearer tokens or an internal header, never cookies.
        return http.csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(cache -> cache.disable())
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, failure) -> ApiAuthenticationFilter.writeError(response, json,
                    new ApiError(401, ErrorMessage.SIGN_IN_REQUIRED)))
                .accessDeniedHandler((request, response, failure) -> ApiAuthenticationFilter.writeError(response, json,
                    new ApiError(403, ErrorMessage.FORBIDDEN))))
            .authorizeHttpRequests(routes -> routes
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/internal/**", "/api/auth/internal/**").hasRole("INTERNAL")
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/verify", "/api/auth/login",
                    "/api/auth/forgot", "/api/auth/reset", "/api/auth/google",
                    "/api/auth/verify/recovery", "/api/auth/verify/resume", "/api/auth/verify/resend", "/api/auth/reset/resend").permitAll()
                .requestMatchers(HttpMethod.GET, "/actuator/health", "/api/rooms", "/api/rooms/destinations",
                    "/api/rooms/amenities", "/api/rooms/photos/*").permitAll()
                .requestMatchers("/api/auth/staff", "/api/auth/staff/*").hasRole("ADMIN")
                .requestMatchers("/api/auth/password").hasAnyRole("CUSTOMER", "STAFF", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/rooms/admin/hotels").hasRole("ADMIN")
                .requestMatchers("/api/rooms/admin/**").hasAnyRole("ADMIN", "STAFF")
                .requestMatchers(HttpMethod.POST, "/api/bookings", "/api/bookings/documents").hasRole("CUSTOMER")
                .requestMatchers(HttpMethod.PATCH, "/api/bookings/*/cancel", "/api/bookings/*/dates").hasRole("CUSTOMER")
                .requestMatchers(HttpMethod.PATCH, "/api/bookings/*/stay", "/api/bookings/*/approve").hasRole("STAFF")
                .requestMatchers("/api/bookings", "/api/bookings/**", "/api/notifications", "/api/notifications/**").authenticated()
                .anyRequest().denyAll())
            .addFilterBefore(new ApiAuthenticationFilter(identity, json), AnonymousAuthenticationFilter.class)
            .build();
    }
}
