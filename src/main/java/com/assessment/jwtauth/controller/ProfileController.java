package com.assessment.jwtauth.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class ProfileController {

    @GetMapping("/profile")
    public Map<String, Object> profile(HttpServletRequest request) {
        return Map.of(
                "userId", request.getAttribute("userId"),
                "role", request.getAttribute("role"),
                "sessionId", request.getAttribute("sessionId")
        );
    }
}
