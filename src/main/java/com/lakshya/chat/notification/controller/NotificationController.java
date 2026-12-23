package com.lakshya.chat.notification.controller;

import com.lakshya.chat.auth.security.CurrentUserService;
import com.lakshya.chat.config.PaginationValidator;
import com.lakshya.chat.notification.dto.NotificationResponse;
import com.lakshya.chat.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Notifications", description = "Retrieve and manage user notifications")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;
    private final PaginationValidator paginationValidator;

    public NotificationController(
            NotificationService notificationService,
            CurrentUserService currentUserService,
            PaginationValidator paginationValidator
    ) {
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
        this.paginationValidator = paginationValidator;
    }

    @GetMapping
    public Page<NotificationResponse> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        paginationValidator.validate(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        Long userId = currentUserService.getCurrentUser().getId();

        return notificationService.getNotifications(userId, pageable);
    }

    @GetMapping("/unread-count")
    public long getUnreadCount() {
        Long userId = currentUserService.getCurrentUser().getId();
        return notificationService.getUnreadCount(userId);
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Long notificationId
    ) {
        Long userId = currentUserService.getCurrentUser().getId();

        notificationService.markAsRead(notificationId, userId);

        return ResponseEntity.noContent().build();
    }
}