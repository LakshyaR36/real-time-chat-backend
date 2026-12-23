package com.lakshya.chat.websocket;

import com.lakshya.chat.presence.PresenceConnection;
import com.lakshya.chat.presence.PresenceRepository;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.Instant;
import java.util.UUID;

@Component
public class WebSocketPresenceListener {

    private final PresenceRepository presenceRepository;
    private final WebSocketSessionRegistry webSocketSessionRegistry;

    private final String serverId = UUID.randomUUID().toString();

    public WebSocketPresenceListener(
            PresenceRepository presenceRepository,
            WebSocketSessionRegistry webSocketSessionRegistry
    ) {
        this.presenceRepository = presenceRepository;
        this.webSocketSessionRegistry = webSocketSessionRegistry;
    }

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.wrap(event.getMessage());

        String connectionId = accessor.getSessionId();

        if (connectionId == null || accessor.getUser() == null) {
            return;
        }

        WebSocketSessionRegistry.SessionMetadata metadata =
                webSocketSessionRegistry.get(connectionId);

        if (metadata == null) {
            System.out.println(
                    "No session metadata found for connection: " + connectionId
            );
            return;
        }

        PresenceConnection connection = new PresenceConnection(
                connectionId,
                metadata.userId(),
                metadata.sessionId(),
                serverId,
                Instant.now()
        );

        presenceRepository.registerConnection(connection);

        System.out.println("PRESENCE REGISTERED");
        System.out.println("USER ID = " + metadata.userId());
        System.out.println("SESSION ID = " + metadata.sessionId());
        System.out.println("CONNECTION ID = " + connectionId);
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {

        String connectionId = event.getSessionId();

        if (connectionId == null) {
            return;
        }

        WebSocketSessionRegistry.SessionMetadata metadata =
                webSocketSessionRegistry.remove(connectionId);

        if (metadata == null) {
            return;
        }

        presenceRepository.disconnect(
                metadata.userId(),
                serverId,
                connectionId
        );

        System.out.println("PRESENCE DISCONNECTED");
        System.out.println("USER ID = " + metadata.userId());
        System.out.println("CONNECTION ID = " + connectionId);
    }
}