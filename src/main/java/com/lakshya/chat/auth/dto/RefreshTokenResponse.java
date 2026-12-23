package com.lakshya.chat.auth.dto;

public record RefreshTokenResponse(
        String accessToken,
        String refreshToken
) {
}