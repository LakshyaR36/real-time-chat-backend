package com.lakshya.chat.auth.dto;

public record LoginResponse(
        Long id,
        String username,
        String email,
        String accessToken,
        String refreshToken
) {
}
