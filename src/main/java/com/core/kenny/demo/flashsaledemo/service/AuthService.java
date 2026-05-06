package com.core.kenny.demo.flashsaledemo.service;

import com.core.kenny.demo.flashsaledemo.dto.request.LoginRequest;
import com.core.kenny.demo.flashsaledemo.dto.response.AuthResponse;
import com.core.kenny.demo.flashsaledemo.entity.User;
import com.core.kenny.demo.flashsaledemo.exception.BusinessException;
import com.core.kenny.demo.flashsaledemo.repository.UserRepository;
import com.core.kenny.demo.flashsaledemo.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Service handling user authentication and registration.
 * Designed to handle initial traffic bursts during login phases.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final UserService userService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Registers a new user and sets an initial balance.
     * Transactional to ensure data integrity.
     */
    @Transactional
    public String register(LoginRequest request) {
        if (userRepository.existsByEmail(request.getIdentity()) ||
                userRepository.existsByPhone(request.getIdentity())) {
            log.warn("Registration attempt failed: User already exists for {}", request.getIdentity());
            throw new BusinessException("User already exists");
        }

        User user = User.builder()
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .balance(BigDecimal.valueOf(5000)) // Standard starting balance for testing
                .build();

        // Simple logic to distinguish between email and phone
        if (request.getIdentity().contains("@")) {
            user.setEmail(request.getIdentity());
        } else {
            user.setPhone(request.getIdentity());
        }

        userRepository.save(user);
        log.info("User registered successfully: {}", request.getIdentity());
        return "Registration successful for " + request.getIdentity();
    }

    /**
     * Authenticates user and returns a JWT token.
     */
    public AuthResponse login(LoginRequest request) {
        // 1. Identity lookup (Email or Phone)
        User user = userService.findUserByIdentity(request.getIdentity());

        // 2. Password validation
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.warn("Login failed: Invalid password for {}", request.getIdentity());
            throw new BusinessException("Invalid credentials");
        }

        // 3. Generate JWT Token
        // It's best practice to use the internal User ID as the subject for consistency
        String token = jwtTokenProvider.generateToken(user.getId().toString());

        log.info("User logged in: {} (ID: {})", request.getIdentity(), request.getIdentity());
        return new AuthResponse(token, "Bearer");
    }
}