package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.config.ApplicationProperties;
import com.propertyrenewal.manager.service.TokenService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtTokenServiceImpl implements TokenService {

    private static final int MINIMUM_SECRET_LENGTH = 32;

    private final SecretKey signingKey;
    private final Duration validity;

    public JwtTokenServiceImpl(ApplicationProperties properties) {
        String secret = properties.jwt().secret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MINIMUM_SECRET_LENGTH) {
            throw new IllegalStateException("JWT_SECRET must be at least " + MINIMUM_SECRET_LENGTH + " characters long");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.validity = Duration.ofMinutes(properties.jwt().expirationMinutes());
    }

    @Override
    public String generateToken(String username) {
        Date issuedAt = new Date();
        return Jwts.builder()
                .subject(username)
                .issuedAt(issuedAt)
                .expiration(new Date(issuedAt.getTime() + validity.toMillis()))
                .signWith(signingKey)
                .compact();
    }

    @Override
    public Optional<String> extractUsername(String token) {
        try {
            String username = Jwts.parser().verifyWith(signingKey).build()
                    .parseSignedClaims(token).getPayload().getSubject();
            return Optional.ofNullable(username);
        } catch (JwtException | IllegalArgumentException invalidToken) {
            return Optional.empty();
        }
    }
}
