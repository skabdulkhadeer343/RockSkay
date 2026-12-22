package com.rockskay.backend.auth.service;

import com.rockskay.backend.auth.entity.RefreshToken;
import com.rockskay.backend.auth.repository.RefreshTokenRepository;
import com.rockskay.backend.auth.exception.InvalidTokenException;
import com.rockskay.backend.auth.exception.TokenExpiredException;
import com.rockskay.backend.common.util.HashUtil;
import com.rockskay.backend.common.util.RandomUtil;
import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final AppProperties appProperties;

    @Transactional
    public String createRefreshToken(User user) {

        String refreshTokenString = RandomUtil.generateSecureToken();

        RefreshToken refreshToken = RefreshToken.builder()
                .token(HashUtil.sha256(refreshTokenString))
                .expiresAt(calculateExpiry())
                .revoked(false)
                .build();

        user.addRefreshToken(refreshToken);

        refreshTokenRepository.save(refreshToken);

        return refreshTokenString;
    }

    @Transactional
    public RefreshToken validateRefreshToken(String refreshToken)
    {
        String refreshTokenHash = HashUtil.sha256(refreshToken);
        RefreshToken token = refreshTokenRepository
                .findByToken(refreshTokenHash)
                .orElseThrow(() ->
                        new InvalidTokenException("Invalid refresh token.")
                );

        if (token.isRevoked()) {
            throw new InvalidTokenException("Refresh token has been revoked.");
        }

        if (token.getExpiresAt().isBefore(Instant.now())) {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
            throw new TokenExpiredException("Refresh token has expired.");
        }

        return token;
    }

    @Transactional
    public void revoke(RefreshToken token) {
        token.setRevoked(true);
        refreshTokenRepository.save(token);
    }

    @Transactional
    public void revokeAllByUserId(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    private Instant calculateExpiry() {
        return Instant.now().plus(
                Duration.ofMinutes(appProperties.getJwt().getRefreshTokenExpiresInMins())
        );
    }
}

