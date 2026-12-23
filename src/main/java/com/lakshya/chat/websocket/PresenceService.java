package com.lakshya.chat.websocket;

import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class PresenceService {
    private final ConcurrentHashMap<Long, Set<String>> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> sessionUsers =
            new ConcurrentHashMap<>();
    public boolean addSession(Long userId, String sessionId) {
        sessionUsers.put(sessionId, userId);
        Set<String> userSessions =
                sessions.computeIfAbsent(
                        userId,
                        k -> ConcurrentHashMap.newKeySet()
                );
        boolean wasOffline = userSessions.isEmpty();
        userSessions.add(sessionId);
        return wasOffline;
    }
    public Long getUserId(String sessionId) {
        return sessionUsers.get(sessionId);
    }
    public boolean removeSession(Long userId, String sessionId) {
        AtomicBoolean becameOffline = new AtomicBoolean(false);
        sessions.computeIfPresent(userId, (key, sessionSet) -> {
            sessionSet.remove(sessionId);
            if (sessionSet.isEmpty()) {
                becameOffline.set(true);
                return null;
            }
            return sessionSet;
        });
        sessionUsers.remove(sessionId);
        return becameOffline.get();
    }
    public boolean isOnline(Long userId){
        return sessions.containsKey(userId);
    }
}
