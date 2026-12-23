package com.lakshya.chat.notification.listener;

import com.lakshya.chat.notification.dto.NotificationResponse;
import com.lakshya.chat.notification.entity.Notification;
import com.lakshya.chat.notification.event.NotificationCreatedEvent;
import com.lakshya.chat.notification.repository.NotificationRepository;
import com.lakshya.chat.websocket.PresenceService;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
public class NotificationWebSocketListener {
    private final PresenceService presenceService;
    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate simpMessagingTemplate;
    public NotificationWebSocketListener(
            PresenceService presenceService,
            NotificationRepository notificationRepository,
            SimpMessagingTemplate simpMessagingTemplate
    ) {
        this.presenceService = presenceService;
        this.notificationRepository = notificationRepository;
        this.simpMessagingTemplate = simpMessagingTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleNotificationCreated(NotificationCreatedEvent event) {
        List<Notification> notifications =
                notificationRepository.findByMessage_IdAndRecipient_IdIn(
                        event.messageId(),
                        event.recipientIds()
                );
        for (Notification notification : notifications) {
            Long recipientId = notification.getRecipient().getId();
            if (!presenceService.isOnline(recipientId)) {
                continue;
            }
            NotificationResponse response =
                    NotificationResponse.from(notification);
            simpMessagingTemplate.convertAndSendToUser(
                    recipientId.toString(),
                    "/queue/notifications",
                    response
            );
        }
    }
}