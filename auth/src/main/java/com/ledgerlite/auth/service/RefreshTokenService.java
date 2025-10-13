//service/RefreshTokenService
package com.ledgerlite.auth.service;


import com.ledgerlite.auth.entity.RefreshToken;
import com.ledgerlite.auth.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.time.Instant;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class RefreshTokenService {


    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;


    @Value("${ledgerlite.refresh.expiration-ms}")
    private long refreshExpMs;


    public RefreshToken createRefreshToken(UUID userId, String rawToken) {
        RefreshToken token = RefreshToken.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .tokenHash(passwordEncoder.encode(rawToken))
                .expiresAt(Instant.now().plusMillis(refreshExpMs))
                .revoked(false)
                .build();
        return refreshTokenRepository.save(token);
    }


    public boolean validate(UUID userId, String rawToken) {
        return refreshTokenRepository.findByUserId(userId)
                .filter(t -> !t.isRevoked())
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .map(t -> passwordEncoder.matches(rawToken, t.getTokenHash()))
                .orElse(false);
    }


    public void revoke(UUID userId) {
        refreshTokenRepository.findByUserId(userId).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }
}