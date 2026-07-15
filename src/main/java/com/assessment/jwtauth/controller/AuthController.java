package com.assessment.jwtauth.controller;

import com.assessment.jwtauth.dto.LoginRequest;
import com.assessment.jwtauth.dto.LoginResponse;
import com.assessment.jwtauth.security.JwtUtil;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AuthController {

    private final JwtUtil jwtUtil;

    private final Map<String, Object[]> users = Map.of(
            "admin@xbs.com", new Object[]{"password123", 1L, "ADMIN"},
            "staff@xbs.com", new Object[]{"password456", 2L, "STAFF"}
    );

    public AuthController(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        Object[] record = users.get(request.getEmail());

        if (record == null || !record[0].equals(request.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        Long userId = (Long) record[1];
        String role = (String) record[2];

        String token = jwtUtil.generateToken(request.getEmail(), userId, role);
        return new LoginResponse(token);
    }
}
