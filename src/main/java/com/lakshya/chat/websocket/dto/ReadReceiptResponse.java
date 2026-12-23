package com.lakshya.chat.websocket.dto;

import java.time.LocalDateTime;

public record ReadReceiptResponse(
        Long messageId,
        Long recipientId,
        String status,
        LocalDateTime readAt
) {
}
