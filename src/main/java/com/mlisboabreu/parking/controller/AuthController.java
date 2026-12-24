package com.mlisboabreu.parking.controller;

import com.mlisboabreu.parking.dto.Dtos.LoginRequest;
import com.mlisboabreu.parking.dto.Dtos.RegisterRequest;
import com.mlisboabreu.parking.dto.Dtos.TokenResponse;
import com.mlisboabreu.parking.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest request) {
        auth.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }
}
