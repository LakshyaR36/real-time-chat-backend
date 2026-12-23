package com.lakshya.chat.presence;

public record SessionRevokedEvent(
        Long userId,
        String sessionId
) {
}