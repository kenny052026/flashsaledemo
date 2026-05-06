package com.core.kenny.demo.flashsaledemo.controller;



import com.core.kenny.demo.flashsaledemo.dto.request.LoginRequest;
import com.core.kenny.demo.flashsaledemo.dto.response.AuthResponse;
import com.core.kenny.demo.flashsaledemo.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controller for handling authentication and user management operations.
 * Base path: /api/v1/auth
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    /**
     * Endpoint for new user registration.
     * @param request Contains username (identity) and password.
     * @return Success message upon successful registration.
     */
    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    /**
     * Endpoint for user login.
     * @param request Contains credentials.
     * @return AuthResponse containing the JWT token and user details.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}