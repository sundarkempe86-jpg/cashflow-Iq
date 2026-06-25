package com.expenseiq.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtService {

    private static final String SECRET = "ExpenseIQ_SuperSecret_JWT_Key_2024_Min32Chars!";
    private static final long   EXPIRY_MS = 86_400_000L; // 24 hours

    private final SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    public String generate(int userId, String username, String role) {
        return Jwts.builder()
            .subject(String.valueOf(userId))
            .claim("username", username)
            .claim("role", role)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + EXPIRY_MS))
            .signWith(key)
            .compact();
    }

    public Claims validate(String token) {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public int extractUserId(String token) {
        return Integer.parseInt(validate(token).getSubject());
    }

    public boolean isValid(String token) {
        try { validate(token); return true; }
        catch (JwtException | IllegalArgumentException e) { return false; }
    }
}
