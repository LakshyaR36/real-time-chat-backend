package com.lakshya.chat.presence;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class SessionRevocationPublisher {

    private static final String CHANNEL = "session:revoked";

    private final StringRedisTemplate redisTemplate;

    public SessionRevocationPublisher(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void publish(SessionRevokedEvent event) {

        String message = event.userId() + ":" + event.sessionId();

        redisTemplate.convertAndSend(CHANNEL, message);
    }
}