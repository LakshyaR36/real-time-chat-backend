
package com.lakshya.chat.websocket.dto;

import java.time.LocalDateTime;

public record DeliveryReceiptResponse(
        Long messageId,
        Long recipientId,
        String status,
        LocalDateTime deliveredAt
) {}
