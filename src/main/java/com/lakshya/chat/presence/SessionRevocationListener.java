
package com.lakshya.chat.presence;

import com.lakshya.chat.websocket.WebSocketSessionRegistry;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class SessionRevocationListener implements MessageListener {

    private final WebSocketSessionRegistry webSocketSessionRegistry;

    public SessionRevocationListener(
            WebSocketSessionRegistry webSocketSessionRegistry
    ) {
        this.webSocketSessionRegistry = webSocketSessionRegistry;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {

        String payload = new String(
                message.getBody(),
                StandardCharsets.UTF_8
        );

        String[] parts = payload.split(":", 2);

        if (parts.length != 2 || parts[1].isBlank()) {
            System.err.println("Invalid session revocation event");
            return;
        }

        try {
            Long userId = Long.valueOf(parts[0]);
            String sessionId = parts[1];

            webSocketSessionRegistry.revokeSession(sessionId);

            System.out.println(
                    "SESSION REVOCATION RECEIVED | USER ID = " + userId
                            + " | SESSION ID = " + sessionId
            );

        } catch (NumberFormatException exception) {
            System.err.println("Invalid user ID in revocation event");
        }
    }
}
