package com.hotel.user.controller;

import com.hotel.common.Identity.Actor;
import com.hotel.user.dto.ChangePasswordRequest;
import com.hotel.user.service.ChangePasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PasswordController {
    private final ChangePasswordService service;

    @GetMapping("/api/auth/password")
    public boolean hasPassword(@AuthenticationPrincipal Actor actor) {
        return service.hasPassword(actor);
    }

    @PostMapping("/api/auth/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@AuthenticationPrincipal Actor actor, @Valid @RequestBody ChangePasswordRequest request) {
        service.change(actor, request);
    }
}
