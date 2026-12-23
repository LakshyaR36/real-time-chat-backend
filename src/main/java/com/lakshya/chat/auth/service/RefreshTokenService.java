package com.lakshya.chat.auth.service;

import com.lakshya.chat.auth.entity.RefreshToken;
import com.lakshya.chat.auth.exception.RefreshTokenExpiredException;
import com.lakshya.chat.auth.exception.RefreshTokenNotFoundException;
import com.lakshya.chat.auth.repository.RefreshTokenRepository;
import com.lakshya.chat.user.entity.User;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;
    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository){
        this.refreshTokenRepository = refreshTokenRepository;
    }
    public RefreshToken createRefreshToken(User user , String sessionId) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setSessionId(sessionId);
        SecureRandom secureRandom = new SecureRandom();
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshToken.setToken(token);
        LocalDateTime now = LocalDateTime.now();
        refreshToken.setCreatedAt(now);
        refreshToken.setExpiresAt(now.plusDays(7));
        return refreshTokenRepository.save(refreshToken);
    }
    public RefreshToken validateRefreshToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository
                .findByToken(token)
                .orElseThrow(() ->
                        new RefreshTokenNotFoundException(
                                "Refresh token not found"
                        )
                );
        if (refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RefreshTokenExpiredException("The Refresh Token has expired");
        }
        return refreshToken;
    }
    @Transactional
    public RefreshToken rotateRefreshToken(String token) {
        RefreshToken oldToken = validateRefreshToken(token);
        refreshTokenRepository.delete(oldToken);
        return createRefreshToken(
                oldToken.getUser(),
                oldToken.getSessionId()
        );
    }
}
