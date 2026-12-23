package com.lakshya.chat.notification.event;

import java.util.List;

public record NotificationCreatedEvent(Long messageId,
        List<Long>recipientIds) {
}
