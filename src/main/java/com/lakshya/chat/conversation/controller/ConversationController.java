package com.lakshya.chat.conversation.controller;


import com.lakshya.chat.config.PaginationValidator;
import com.lakshya.chat.conversation.dto.*;
import com.lakshya.chat.conversation.entity.Conversation;
import com.lakshya.chat.conversation.entity.ConversationMember;
import com.lakshya.chat.conversation.entity.Message;
import com.lakshya.chat.conversation.service.ConversationService;
import com.lakshya.chat.conversation.service.MessageService;
import com.lakshya.chat.user.entity.User;
import com.lakshya.chat.user.exception.UserNotFoundException;
import com.lakshya.chat.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@Tag(
        name = "Conversations",
        description = "Create, manage, and retrieve conversations and their members"
)
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/conversations")
@Validated
public class ConversationController {
    private final ConversationService conversationService;
    private final UserRepository userRepository;
    private final MessageService messageService;
    private final PaginationValidator paginationValidator;
    public ConversationController(ConversationService conversationService,UserRepository userRepository, MessageService messageService,PaginationValidator paginationValidator){
        this.conversationService = conversationService;
        this.userRepository = userRepository;
        this.messageService = messageService;
        this.paginationValidator = paginationValidator;

    }
    @GetMapping("/{conversationId}")
    public ConversationResponse getConversation(
            @PathVariable Long conversationId
    ) {
        Conversation conversation =
                conversationService.getConversation(conversationId);

        return ConversationResponse.from(conversation);
    }
    @GetMapping("/{conversationId}/messages")
    public Page<MessageResponse> getMessages(
            @PathVariable Long conversationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @PageableDefault(
                    size = 20,
                    sort = {"createdAt", "id"},
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        paginationValidator.validate(page, size);
        return messageService
                .getMessages(conversationId, pageable)
                .map(MessageResponse::from);
    }
    @PostMapping("/{conversationId}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request
    ) {
        Message message = messageService.sendMessage(
                conversationId,
                request.content()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(MessageResponse.from(message));
    }

    @PostMapping("/{conversationId}/members")
    public ResponseEntity<Void> addMember(
            @PathVariable Long conversationId,
            @Valid @RequestBody AddMemberRequest request
    ) {
        User userToAdd = userRepository
                .findById(request.userId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User not found: " + request.userId()
                        )
                );

        conversationService.addMember(
                userToAdd,
                conversationId
        );

        return ResponseEntity.noContent().build();
    }
    @GetMapping("/{conversationId}/members")
    public List<MemberResponse> getMembers(
            @PathVariable Long conversationId
    ) {
        List<ConversationMember> members =
                conversationService.getMembers(conversationId);

        return members.stream()
                .map(MemberResponse::from)
                .toList();
    }
    @DeleteMapping("/{conversationId}/members/{userId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable Long conversationId,
            @PathVariable Long userId
    ) {
        User target = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User not found: " + userId
                        )
                );

        conversationService.removeMember(
                target,
                conversationId
        );

        return ResponseEntity.noContent().build();
    }
    @PostMapping
    public ResponseEntity<ConversationResponse> createConversation(
            @Valid @RequestBody CreateConversationRequest request
    ) {
        User user2 = userRepository
                .findById(request.userId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User not found: " + request.userId()
                        )
                );

        Conversation conversation =
                conversationService.createConversation(user2);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ConversationResponse.from(conversation));
    }
    @GetMapping("/{conversationId}/messages/search")
    public Page<MessageResponse> searchMessages(
            @PathVariable Long conversationId,
            @RequestParam @NotBlank @Size(max = 100) String query,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @PageableDefault(
                    size = 20,
                    sort = {"createdAt", "id"},
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ){
        paginationValidator.validate(page, size);
        return messageService.searchMessages(conversationId,query,pageable)
                .map(MessageResponse::from);
    }
}
