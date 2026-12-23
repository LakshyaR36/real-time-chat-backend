package com.lakshya.chat.notification.listener;

import com.lakshya.chat.conversation.entity.Message;
import com.lakshya.chat.conversation.entity.MessageReceipt;
import com.lakshya.chat.conversation.repository.MessageReceiptRepository;
import com.lakshya.chat.conversation.repository.MessageRepository;
import com.lakshya.chat.notification.event.MessageCreatedEvent;
import com.lakshya.chat.notification.event.NotificationCreatedEvent;
import com.lakshya.chat.notification.service.NotificationService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class NotificationEventListener {
    private final MessageRepository messageRepository;
    private final MessageReceiptRepository messageReceiptRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher applicationEventPublisher;
    public NotificationEventListener(MessageRepository messageRepository,
                                     MessageReceiptRepository messageReceiptRepository,
                                     NotificationService notificationService,
                                     ApplicationEventPublisher applicationEventPublisher
    ){
        this.messageRepository = messageRepository;
        this.messageReceiptRepository = messageReceiptRepository;
        this.notificationService = notificationService;
        this.applicationEventPublisher = applicationEventPublisher;
    }
    @EventListener
    public void handleMessageCreated(MessageCreatedEvent event) {
        Message message = messageRepository.findById(event.messageId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Message Not Found")
                );
        List<MessageReceipt> receipts =
                messageReceiptRepository.findByMessageId(message.getId());
        List<Long> recipientIds = new ArrayList<>();
        for (MessageReceipt receipt : receipts) {
            recipientIds.add(receipt.getRecipient().getId());
        }
        notificationService.createMessageNotifications(message, recipientIds);
        applicationEventPublisher.publishEvent(
                new NotificationCreatedEvent(message.getId(), recipientIds)
        );
    }
}
