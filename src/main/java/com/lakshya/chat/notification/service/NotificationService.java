package com.lakshya.chat.notification.service;

import com.lakshya.chat.conversation.entity.Message;
import com.lakshya.chat.notification.dto.NotificationResponse;
import com.lakshya.chat.notification.entity.Notification;
import com.lakshya.chat.notification.entity.NotificationType;
import com.lakshya.chat.notification.repository.NotificationRepository;
import com.lakshya.chat.user.entity.User;
import com.lakshya.chat.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository){
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void createMessageNotifications(
            Message message,
            List<Long> recipientIds
    ){
        Iterable<User> users = userRepository.findAllById(recipientIds);
        List<User> recipients = new ArrayList<>();
        for (User user : users) {
            recipients.add(user);
        }
        if (recipients.size() != recipientIds.size()) {
            throw new IllegalArgumentException(
                    "One or more recipients could not be found"
            );
        }
        List<Notification> notifications = new ArrayList<>();
        for(User recipient : recipients){
            Notification notification =
                    new Notification(
                            recipient,
                            message,
                            NotificationType.NEW_MESSAGE
                    );
            notifications.add(notification);
        }
        notificationRepository.saveAll(notifications);
    }
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotifications(
            Long userId,
            Pageable pageable
    ) {
        return notificationRepository
                .findAllByRecipient_IdOrderByCreatedAtDescIdDesc(
                        userId, pageable
                )
                .map(NotificationResponse::from);
    }
    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository
                .countByRecipient_IdAndReadAtIsNull(userId);
    }
    @Transactional
    public void markAsRead(Long notificationId, Long userId) {

        Notification notification = notificationRepository
                .findByIdAndRecipient_Id(notificationId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Notification Not Found")
                );

        notification.markAsRead();
    }
}
