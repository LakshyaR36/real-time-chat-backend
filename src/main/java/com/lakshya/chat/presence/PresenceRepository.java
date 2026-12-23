package com.lakshya.chat.presence;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PresenceRepository {
    private final StringRedisTemplate redisTemplate;
    private static final long CONNECTION_TTL_SECONDS = 60;
    private static final DefaultRedisScript<Long> REGISTER_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    redis.call('HSET', KEYS[1],
                        'userId', ARGV[1],
                        'sessionId', ARGV[2],
                        'serverId', ARGV[3],
                        'createdAt', ARGV[4]
                    )

                    redis.call('EXPIRE', KEYS[1], ARGV[5])

                    redis.call('ZADD', KEYS[2],
                        ARGV[6],
                        ARGV[7]
                    )

                    redis.call('ZADD', KEYS[3],
                        ARGV[8],
                        ARGV[9]
                    )

                    return 1
                    """,
                    Long.class
            );
    public PresenceRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    public void registerConnection(PresenceConnection connection) {

        String connectionKey =
                "connection:" + connection.connectionId();

        String userConnectionsKey =
                "user:" + connection.userId() + ":connections";

        String globalConnectionsKey =
                "presence:connections";

        long now = System.currentTimeMillis();

        long expiryTime =
                now + (CONNECTION_TTL_SECONDS * 1000L);

        Long result = redisTemplate.execute(
                REGISTER_SCRIPT,

                List.of(
                        connectionKey,
                        userConnectionsKey,
                        globalConnectionsKey
                ),

                connection.userId().toString(),
                connection.sessionId(),
                connection.serverId(),
                connection.createdAt().toString(),
                String.valueOf(CONNECTION_TTL_SECONDS),
                String.valueOf(now),
                connection.connectionId(),
                String.valueOf(expiryTime),
                connection.userId() + ":" + connection.connectionId()
        );

        if (!Long.valueOf(1L).equals(result)) {
            throw new IllegalStateException(
                    "Failed to register presence connection"
            );
        }
    }


    private static final DefaultRedisScript<Long> HEARTBEAT_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    if redis.call('EXISTS', KEYS[1]) == 0 then
                        return 0
                    end

                    local storedUserId =
                        redis.call('HGET', KEYS[1], 'userId')

                    if storedUserId ~= ARGV[3] then
                        return -1
                    end

                    redis.call('ZADD', KEYS[2], ARGV[1], ARGV[2])

                    redis.call('EXPIRE', KEYS[1], ARGV[4])

                    redis.call('ZADD', KEYS[3],
                        ARGV[5],
                        ARGV[6]
                    )

                    return 1
                    """,
                    Long.class
            );

    public boolean heartbeat(Long userId, String connectionId) {

        String connectionKey =
                "connection:" + connectionId;

        String userConnectionsKey =
                "user:" + userId + ":connections";

        String globalConnectionsKey =
                "presence:connections";

        long now = System.currentTimeMillis();

        long expiryTime =
                now + (CONNECTION_TTL_SECONDS * 1000L);

        Long result = redisTemplate.execute(
                HEARTBEAT_SCRIPT,

                List.of(
                        connectionKey,
                        userConnectionsKey,
                        globalConnectionsKey
                ),

                String.valueOf(now),
                connectionId,
                userId.toString(),
                String.valueOf(CONNECTION_TTL_SECONDS),
                String.valueOf(expiryTime),
                userId + ":" + connectionId
        );

        return Long.valueOf(1L).equals(result);
    }


    private static final DefaultRedisScript<Long> DISCONNECT_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    if redis.call('EXISTS', KEYS[1]) == 0 then
                        return 0
                    end

                    local storedUserId =
                        redis.call('HGET', KEYS[1], 'userId')

                    local storedServerId =
                        redis.call('HGET', KEYS[1], 'serverId')

                    if storedUserId ~= ARGV[1] then
                        return -1
                    end

                    if storedServerId ~= ARGV[2] then
                        return -1
                    end

                    redis.call('DEL', KEYS[1])

                    redis.call('ZREM', KEYS[2], ARGV[3])

                    redis.call('ZREM', KEYS[3], ARGV[4])

                    return 1
                    """,
                    Long.class
            );
    private static final DefaultRedisScript<Long> RECONCILE_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local expiredConnections = redis.call(
                        'ZRANGEBYSCORE',
                        KEYS[1],
                        '-inf',
                        ARGV[1],
                        'LIMIT',
                        0,
                        100
                    )

                    local removedCount = 0

                    for _, member in ipairs(expiredConnections) do

                        local separator = string.find(member, ':')

                        if separator then

                            local userId =
                                string.sub(member, 1, separator - 1)

                            local connectionId =
                                string.sub(member, separator + 1)

                            redis.call(
                                'ZREM',
                                'user:' .. userId .. ':connections',
                                connectionId
                            )

                            redis.call(
                                'ZREM',
                                KEYS[1],
                                member
                            )

                            removedCount = removedCount + 1
                        end
                    end

                    return removedCount
                    """,
                    Long.class
            );
    public Long reconcileExpiredConnections(long currentTimeMillis) {

        return redisTemplate.execute(
                RECONCILE_SCRIPT,
                List.of("presence:connections"),
                String.valueOf(currentTimeMillis)
        );
    }


    public boolean disconnect(
            Long userId,
            String connectionId,
            String serverId
    ) {

        String connectionKey = "connection:" + connectionId;

        String userConnectionsKey =
                "user:" + userId + ":connections";

        String globalConnectionsKey =
                "presence:connections";

        Long result = redisTemplate.execute(
                DISCONNECT_SCRIPT,

                List.of(
                        connectionKey,
                        userConnectionsKey,
                        globalConnectionsKey
                ),

                userId.toString(),
                serverId,
                connectionId,
                userId + ":" + connectionId
        );

        return Long.valueOf(1L).equals(result);
    }


    private static final DefaultRedisScript<Long> PRESENCE_LOOKUP_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local connectionIds =
                        redis.call('ZRANGE', KEYS[1], 0, 99)

                    if #connectionIds == 0 then
                        return 0
                    end

                    for _, connectionId in ipairs(connectionIds) do

                        local connectionKey =
                            'connection:' .. connectionId

                        if redis.call('EXISTS', connectionKey) == 0 then
                            redis.call('ZREM', KEYS[1], connectionId)
                        else
                            return 1
                        end

                    end

                    if #connectionIds == 100 then
                        return 2
                    end

                    return 0
                    """,
                    Long.class
            );




    public boolean isUserOnline(Long userId) {

        String userConnectionsKey =
                "user:" + userId + ":connections";

        while (true) {

            Long result = redisTemplate.execute(
                    PRESENCE_LOOKUP_SCRIPT,
                    List.of(userConnectionsKey)
            );

            if (Long.valueOf(1L).equals(result)) {
                return true;
            }

            if (Long.valueOf(0L).equals(result)) {
                return false;
            }

            if (!Long.valueOf(2L).equals(result)) {
                throw new IllegalStateException(
                        "Unexpected presence lookup result"
                );
            }
        }
    }


}