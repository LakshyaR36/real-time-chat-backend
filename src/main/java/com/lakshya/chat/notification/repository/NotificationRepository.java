package com.lakshya.chat.notification.repository;

import com.lakshya.chat.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {
    Page<Notification> findAllByRecipient_IdOrderByCreatedAtDescIdDesc(
            Long recipientId,
            Pageable pageable
    );
    Page<Notification> findAllByRecipient_IdAndReadAtIsNullOrderByCreatedAtDescIdDesc(
            Long recipientId,
            Pageable pageable
    );
    long countByRecipient_IdAndReadAtIsNull(Long recipientId);
    Optional<Notification> findByIdAndRecipient_Id(
            Long notificationId,
            Long recipientId
    );
    Page<Notification> findAllByRecipient_IdAndReadAtIsNullAndCreatedAtAfterOrderByCreatedAtDescIdDesc(
            Long recipientId,
            LocalDateTime timestamp,
            Pageable pageable
    );
    List<Notification> findByMessage_IdAndRecipient_IdIn(
            Long messageId,
            List<Long> recipientIds
    );
}