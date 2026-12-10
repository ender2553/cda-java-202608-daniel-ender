package com.peerpay.controller;

import com.peerpay.domain.AppUser;
import com.peerpay.dto.LoginRequest;
import com.peerpay.dto.RegisterRequest;
import com.peerpay.dto.RegisterResponse;
import com.peerpay.dto.TokenResponse;
import com.peerpay.service.AuthService;
import com.peerpay.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Thin on purpose: bind, validate, call the service, return. No business rules here. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegistrationService registrationService;
    private final AuthService authService;

    public AuthController(RegistrationService registrationService, AuthService authService) {
        this.registrationService = registrationService;
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        AppUser user = registrationService.register(request);
        return new RegisterResponse(user.id(), user.handle());
    }

    /** 200 with a token, or the same 401 for every kind of failure (FR-13). */
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.handle(), request.password());
    }
}
