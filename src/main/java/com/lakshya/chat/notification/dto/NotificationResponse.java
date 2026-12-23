
package com.lakshya.chat.notification.dto;

import com.lakshya.chat.notification.entity.Notification;
import com.lakshya.chat.notification.entity.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long recipientId,
        Long messageId,
        NotificationType type,
        LocalDateTime createdAt,
        LocalDateTime readAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getRecipient().getId(),
                notification.getMessage() == null
                        ? null
                        : notification.getMessage().getId(),
                notification.getType(),
                notification.getCreatedAt(),
                notification.getReadAt()
        );
    }
}
