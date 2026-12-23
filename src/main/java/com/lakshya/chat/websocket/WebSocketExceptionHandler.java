package com.lakshya.chat.websocket;

import com.lakshya.chat.websocket.dto.WebSocketErrorResponse;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class WebSocketExceptionHandler {

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketExceptionHandler(
            SimpMessagingTemplate messagingTemplate
    ) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageExceptionHandler(MethodArgumentNotValidException.class)
    public void handleValidationException(
            MethodArgumentNotValidException exception,
            Principal principal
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

        WebSocketErrorResponse response =
                new WebSocketErrorResponse(errorMessage);

        messagingTemplate.convertAndSendToUser(
                principal.getName(),
                "/queue/errors",
                response
        );
    }
}