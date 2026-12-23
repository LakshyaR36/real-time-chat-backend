package com.lakshya.chat.websocket;

import com.lakshya.chat.auth.security.CurrentUserService;
import com.lakshya.chat.conversation.dto.MessageResponse;
import com.lakshya.chat.conversation.entity.Message;
import com.lakshya.chat.conversation.entity.MessageReceipt;
import com.lakshya.chat.conversation.service.MessageService;
import com.lakshya.chat.user.entity.User;
import com.lakshya.chat.websocket.dto.DeliveryReceiptResponse;
import com.lakshya.chat.websocket.dto.ReadReceiptResponse;
import com.lakshya.chat.websocket.dto.SendMessageWsRequest;
import com.lakshya.chat.websocket.dto.WebSocketErrorResponse;
import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class ChatWebSocketController {

    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final CurrentUserService currentUserService;

    public ChatWebSocketController(
            MessageService messageService,
            SimpMessagingTemplate messagingTemplate,
            CurrentUserService currentUserService
    ) {
        this.messageService = messageService;
        this.messagingTemplate = messagingTemplate;
        this.currentUserService = currentUserService;
    }

    @MessageMapping("/conversations/{conversationId}/messages")
    public void sendMessage(
            @DestinationVariable Long conversationId,
            @Valid SendMessageWsRequest request,
            Principal principal
    ) {

        User requester =
                currentUserService.getCurrentUser(principal);

        Message message =
                messageService.sendMessage(
                        conversationId,
                        request.content(),
                        requester
                );

        MessageResponse response =
                MessageResponse.from(message);

        messagingTemplate.convertAndSend(
                "/topic/conversations/" + conversationId,
                response
        );
    }

    @MessageExceptionHandler(MethodArgumentNotValidException.class)
    @SendToUser(
            value = "/queue/errors",
            broadcast = false
    )
    public WebSocketErrorResponse handleValidationException(
            MethodArgumentNotValidException exception
    ) {

        String errorMessage =
                exception.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .findFirst()
                        .map(error -> error.getDefaultMessage())
                        .orElse("Invalid message");

        System.out.println(
                "WEBSOCKET VALIDATION ERROR = " + errorMessage
        );

        return new WebSocketErrorResponse(errorMessage);
    }


    @MessageMapping("/messages/{messageId}/delivered")
    public void acknowledgeDelivery(
            @DestinationVariable Long messageId,
            Principal principal
    ) {
        User requester = currentUserService.getCurrentUser(principal);

        MessageReceipt receipt =
                messageService.acknowledgeDelivery(messageId, requester);

        DeliveryReceiptResponse response = new DeliveryReceiptResponse(
                receipt.getMessage().getId(),
                requester.getId(),
                receipt.getStatus().name(),
                receipt.getDeliveredAt()
        );

        Long senderId = receipt.getMessage().getSender().getId();

        messagingTemplate.convertAndSendToUser(
                senderId.toString(),
                "/queue/delivery",
                response
        );
    }
    @MessageMapping("/messages/{messageId}/read")
    public void acknowledgeRead(
            @DestinationVariable Long messageId,
            Principal principal
    ) {
        User requester = currentUserService.getCurrentUser(principal);

        MessageReceipt receipt =
                messageService.acknowledgeRead(messageId, requester);

        ReadReceiptResponse response = new ReadReceiptResponse(
                receipt.getMessage().getId(),
                requester.getId(),
                receipt.getStatus().name(),
                receipt.getReadAt()
        );

        Long senderId = receipt.getMessage().getSender().getId();

        messagingTemplate.convertAndSendToUser(
                senderId.toString(),
                "/queue/read-receipts",
                response
        );
    }
}