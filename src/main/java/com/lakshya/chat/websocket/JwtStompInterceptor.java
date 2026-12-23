
package com.lakshya.chat.websocket;

import com.lakshya.chat.auth.security.JwtService;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

@Component
public class JwtStompInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final WebSocketSessionRegistry webSocketSessionRegistry;

    public JwtStompInterceptor(
            JwtService jwtService,
            WebSocketSessionRegistry webSocketSessionRegistry
    ) {
        this.jwtService = jwtService;
        this.webSocketSessionRegistry = webSocketSessionRegistry;
    }

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel
    ) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null) {
            throw new IllegalStateException(
                    "STOMP message accessor unavailable"
            );
        }

        StompCommand command = accessor.getCommand();

        // Authenticate new WebSocket connections.
        if (StompCommand.CONNECT.equals(command)) {

            System.out.println("STOMP CONNECT INTERCEPTED");

            String authorization =
                    accessor.getFirstNativeHeader("Authorization");

            if (authorization == null ||
                    !authorization.startsWith("Bearer ")) {
                throw new IllegalArgumentException(
                        "Missing or invalid Authorization header"
                );
            }

            String token = authorization.substring(7);

            if (!jwtService.isTokenValid(token)) {
                throw new IllegalArgumentException("Invalid JWT");
            }

            String userId = jwtService.extractUserId(token);
            String sessionId = jwtService.extractSessionId(token);

            if (sessionId == null || sessionId.isBlank()) {
                throw new IllegalArgumentException(
                        "JWT session ID is missing"
                );
            }

            String connectionId = accessor.getSessionId();

            if (connectionId == null) {
                throw new IllegalStateException(
                        "STOMP session ID unavailable"
                );
            }

            if (webSocketSessionRegistry.isSessionRevoked(sessionId)) {
                throw new IllegalArgumentException(
                        "Session has been revoked"
                );
            }

            accessor.setUser(() -> userId);

            webSocketSessionRegistry.register(
                    connectionId,
                    Long.valueOf(userId),
                    sessionId
            );

            System.out.println("JWT USER ID = " + userId);
            System.out.println("JWT SESSION ID = " + sessionId);
            System.out.println("CONNECTION ID = " + connectionId);
            System.out.println("PRINCIPAL SET");

            return message;
        }

        // Always allow DISCONNECT so cleanup can execute.
        if (StompCommand.DISCONNECT.equals(command)) {
            return message;
        }

        // Reject all other messages from revoked sessions.
        String connectionId = accessor.getSessionId();

        if (connectionId != null) {

            WebSocketSessionRegistry.SessionMetadata metadata =
                    webSocketSessionRegistry.get(connectionId);

            if (metadata != null &&
                    webSocketSessionRegistry.isSessionRevoked(
                            metadata.sessionId()
                    )) {

                throw new IllegalArgumentException(
                        "Session has been revoked"
                );
            }
        }

        return message;
    }
}
