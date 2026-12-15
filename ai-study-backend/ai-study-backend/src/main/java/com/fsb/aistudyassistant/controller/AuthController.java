package com.fsb.aistudyassistant.controller;

import com.fsb.aistudyassistant.dto.Dtos.AuthResponse;
import com.fsb.aistudyassistant.dto.Dtos.LoginRequest;
import com.fsb.aistudyassistant.dto.Dtos.RefreshRequest;
import com.fsb.aistudyassistant.dto.Dtos.RegisterRequest;
import com.fsb.aistudyassistant.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
        return authService.register(r);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) {
        return authService.login(r);
    }

    @PostMapping("/refresh-token")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest r) {
        return authService.refresh(r);
    }
}
