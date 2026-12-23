
package com.lakshya.chat.websocket;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WebSocketSessionRegistry {

    public record SessionMetadata(
            Long userId,
            String sessionId
    ) {}

    private final Map<String, SessionMetadata> sessions =
            new ConcurrentHashMap<>();

    private final Set<String> revokedSessions =
            ConcurrentHashMap.newKeySet();

    public void register(
            String connectionId,
            Long userId,
            String sessionId
    ) {
        sessions.put(
                connectionId,
                new SessionMetadata(userId, sessionId)
        );
    }

    public SessionMetadata get(String connectionId) {
        return sessions.get(connectionId);
    }

    public SessionMetadata remove(String connectionId) {
        return sessions.remove(connectionId);
    }

    public void revokeSession(String sessionId) {
        revokedSessions.add(sessionId);
    }

    public boolean isSessionRevoked(String sessionId) {
        return revokedSessions.contains(sessionId);
    }
}
