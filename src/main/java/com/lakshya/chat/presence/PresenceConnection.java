
package com.lakshya.chat.presence;

import java.time.Instant;

public record PresenceConnection(
        String connectionId,
        Long userId,
        String sessionId,
        String serverId,
        Instant createdAt
) {
}
