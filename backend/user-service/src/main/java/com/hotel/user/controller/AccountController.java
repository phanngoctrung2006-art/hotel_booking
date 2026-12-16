package com.hotel.user.controller;

import com.hotel.user.dto.*;
import com.hotel.user.service.RegistrationService;
import com.hotel.user.service.PasswordAuthenticationService;
import com.hotel.user.service.PasswordRecoveryService;
import com.hotel.user.service.GoogleAccountService;
import com.hotel.user.service.StaffAssignmentService;
import com.hotel.common.Identity.Actor;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AccountController {
    private final RegistrationService registrationService;
    private final PasswordAuthenticationService passwordAuthenticationService;
    private final PasswordRecoveryService passwordRecoveryService;
    private final GoogleAccountService googleAccountService;
    private final StaffAssignmentService staffAssignmentService;
    public AccountController(RegistrationService registrationService, PasswordAuthenticationService passwordAuthenticationService, PasswordRecoveryService passwordRecoveryService, GoogleAccountService googleAccountService, StaffAssignmentService staffAssignmentService) {
        this.registrationService = registrationService;
        this.passwordAuthenticationService = passwordAuthenticationService;
        this.passwordRecoveryService = passwordRecoveryService;
        this.googleAccountService = googleAccountService;
        this.staffAssignmentService = staffAssignmentService;
    }

    @PostMapping("/register")
    public OtpSentResponse register(@Valid @RequestBody RegisterRequest input) {
        return registrationService.register(input);
    }

    @PostMapping("/verify")
    public SessionResponse verify(@Valid @RequestBody VerifyEmailRequest input) {
        return registrationService.verify(input);
    }

    @PostMapping("/verify/recovery")
    public OtpSentResponse verifyForRecovery(@Valid @RequestBody CredentialsRequest input) {
        return registrationService.verifyForRecovery(input);
    }

    @PostMapping("/verify/resume")
    public OtpSentResponse resumeVerification(@Valid @RequestBody CredentialsRequest input) {
        return registrationService.resume(input);
    }

    @PostMapping("/verify/resend")
    public OtpSentResponse resendVerification(@Valid @RequestBody CredentialsRequest input) {
        return registrationService.resend(input);
    }

    @PostMapping("/reset/resend")
    public OtpSentResponse resendReset(@Valid @RequestBody CredentialsRequest input) {
        return passwordRecoveryService.resend(input);
    }

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody CredentialsRequest input) {
        return passwordAuthenticationService.login(input);
    }

    @PostMapping("/forgot")
    public OtpSentResponse forgot(@Valid @RequestBody CredentialsRequest input) {
        return passwordRecoveryService.forgot(input);
    }

    @PostMapping("/reset")
    public PasswordResetResponse reset(@Valid @RequestBody ResetPasswordRequest input) {
        return passwordRecoveryService.reset(input);
    }

    @PostMapping("/google")
    public SessionResponse google(@Valid @RequestBody GoogleSignInRequest input) {
        return googleAccountService.google(input);
    }

    @GetMapping("/staff")
    public java.util.List<StaffResponse> staff(@AuthenticationPrincipal Actor actor) {
        return staffAssignmentService.list(actor);
    }

    @DeleteMapping("/staff/{id}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void revokeStaff(@AuthenticationPrincipal Actor actor, @PathVariable long id) {
        staffAssignmentService.revoke(actor, id);
    }

    @PatchMapping("/staff")
    public void assign(@AuthenticationPrincipal Actor actor,
            @Valid @RequestBody AssignStaffRequest assignment) {
        staffAssignmentService.assign(actor, assignment);
    }

    @GetMapping("/internal/actors/{id}")
    public Actor currentActor(@PathVariable long id) {
        return staffAssignmentService.currentActor(id);
    }
}
