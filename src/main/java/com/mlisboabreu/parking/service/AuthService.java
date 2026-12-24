package com.mlisboabreu.parking.service;

import com.mlisboabreu.parking.dto.Dtos.LoginRequest;
import com.mlisboabreu.parking.dto.Dtos.RegisterRequest;
import com.mlisboabreu.parking.dto.Dtos.TokenResponse;
import com.mlisboabreu.parking.entity.AppUser;
import com.mlisboabreu.parking.exception.ConflictException;
import com.mlisboabreu.parking.exception.InvalidCredentialsException;
import com.mlisboabreu.parking.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public AuthService(UserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    public void register(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email already registered");
        }
        users.save(new AppUser(email, encoder.encode(request.password())));
    }

    public TokenResponse login(LoginRequest request) {
        AppUser user = users.findByEmail(request.email().toLowerCase())
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return new TokenResponse(tokens.issue(user.getEmail()), "Bearer");
    }
}
