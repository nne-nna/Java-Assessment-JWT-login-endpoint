package com.assessment.jwtauth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    // Demo only — in a real service this comes from an env var / secret manager, never hardcoded.
    private final SecretKey signingKey = Keys.hmacShaKeyFor(
            "this-is-a-demo-secret-key-only-use-env-vars-in-prod!".getBytes());

    private static final long EXPIRY_MS = 1000 * 60 * 60; // 1 hour

    public String generateToken(String email, Long userId, String role) {
        String sessionId = UUID.randomUUID().toString();
        Date now = new Date();
        Date expiry = new Date(now.getTime() + EXPIRY_MS);

        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .claim("sessionId", sessionId)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
