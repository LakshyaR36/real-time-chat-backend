package com.lakshya.chat.websocket.dto;

public record PresenceResponse(
        Long userId,
        String status
) {
}
