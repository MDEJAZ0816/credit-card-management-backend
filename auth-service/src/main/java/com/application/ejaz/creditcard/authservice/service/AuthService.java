package com.application.ejaz.creditcard.authservice.service;

import com.application.ejaz.creditcard.authservice.DTO.AuthResponse;
import com.application.ejaz.creditcard.authservice.DTO.LoginRequest;
import com.application.ejaz.creditcard.authservice.DTO.RegisterRequest;

import com.application.ejaz.creditcard.authservice.entity.User;
import com.application.ejaz.creditcard.authservice.repository.UserRepository;
import com.application.ejaz.creditcard.authservice.security.JwtUtil;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(
            UserRepository repository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    // Register a new customer
    public String register(RegisterRequest request) {

        // Check duplicate email
        if (repository.existsByEmail(request.email())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already registered"
            );
        }

        // Create user
        User user = new User();

        user.setName(request.name());
        user.setEmail(request.email());

        // Hash password using BCrypt
        user.setPassword(
                passwordEncoder.encode(request.password())
        );

        // Public registration always creates a customer
        user.setRole("ROLE_CUSTOMER");
        user.setEnabled(true);

        // Save user
        repository.save(user);

        return "Customer registered successfully";
    }

    // Authenticate customer and generate JWT
    public AuthResponse login(LoginRequest request) {

        User user = repository.findByEmail(request.email())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Invalid email or password"
                        )
                );

        // Verify password
        if (!passwordEncoder.matches(
                request.password(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        // Check whether account is enabled
        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account is disabled"
            );
        }

        // Generate JWT containing email and role
        String token = jwtUtil.generateToken(
                user.getEmail(),
                user.getRole()
        );

        return new AuthResponse(
                token,
                "Login successful",
                user.getEmail(),
                user.getRole()
        );
    }
}
