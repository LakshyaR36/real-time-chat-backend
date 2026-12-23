
package com.lakshya.chat.websocket;

import com.lakshya.chat.presence.PresenceRepository;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

@Controller
public class PresenceController {

    private final PresenceRepository presenceRepository;

    public PresenceController(PresenceRepository presenceRepository) {
        this.presenceRepository = presenceRepository;
    }

    @MessageMapping("/presence/heartbeat")
    public void heartbeat(SimpMessageHeaderAccessor accessor) {

        String connectionId = accessor.getSessionId();

        if (accessor.getUser() == null || connectionId == null) {
            return;
        }

        Long userId = Long.valueOf(accessor.getUser().getName());

        presenceRepository.heartbeat(userId, connectionId);
    }
}
