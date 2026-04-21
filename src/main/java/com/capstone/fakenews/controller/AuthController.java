package com.capstone.fakenews.controller;

import com.capstone.fakenews.dto.AuthResponse;
import com.capstone.fakenews.dto.LoginRequest;
import com.capstone.fakenews.dto.RegisterRequest;
import com.capstone.fakenews.dto.UserProfileDto;
import com.capstone.fakenews.repository.UserRepository;
import com.capstone.fakenews.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    public AuthController(AuthService authService, UserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileDto> me(Authentication authentication) {
        String email = authentication.getName();
        var user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));
        return ResponseEntity.ok(new UserProfileDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getCreatedAt()
        ));
    }
}
