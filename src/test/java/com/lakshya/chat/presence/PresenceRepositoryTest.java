
package com.lakshya.chat.presence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PresenceRepositoryTest {

    @Autowired
    private PresenceRepository presenceRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Test
    void shouldRegisterConnectionInRedis() {

        String connectionId = UUID.randomUUID().toString();

        PresenceConnection connection = new PresenceConnection(
                connectionId,
                42L,
                "session-S1",
                "server-A",
                Instant.now()
        );

        presenceRepository.registerConnection(connection);

        String connectionKey = "connection:" + connectionId;
        String userConnectionsKey = "user:42:connections";

        // Verify Hash
        assertEquals(
                "42",
                redisTemplate.opsForHash()
                        .get(connectionKey, "userId")
        );

        assertEquals(
                "session-S1",
                redisTemplate.opsForHash()
                        .get(connectionKey, "sessionId")
        );

        // Verify Sorted Set
        assertTrue(
                Boolean.TRUE.equals(
                        redisTemplate.opsForZSet()
                                .score(userConnectionsKey, connectionId) != null
                )
        );

        // Verify TTL
        Long ttl = redisTemplate.getExpire(connectionKey);

        assertTrue(ttl > 0 && ttl <= 60);

        // Cleanup
        redisTemplate.delete(connectionKey);
        redisTemplate.opsForZSet()
                .remove(userConnectionsKey, connectionId);
    }


    @Test
    void shouldRefreshConnectionOnHeartbeat() {

        String connectionId = UUID.randomUUID().toString();

        PresenceConnection connection = new PresenceConnection(
                connectionId,
                42L,
                "session-S1",
                "server-A",
                Instant.now()
        );

        presenceRepository.registerConnection(connection);

        String connectionKey = "connection:" + connectionId;
        String userConnectionsKey = "user:42:connections";
        String globalConnectionsKey = "presence:connections";
        String globalMember = "42:" + connectionId;

        try {
            // Capture initial TTL and score
            Long initialTtl = redisTemplate.getExpire(connectionKey);

            Double initialScore = redisTemplate.opsForZSet()
                    .score(userConnectionsKey, connectionId);

            // Capture initial global expiry score
            Double initialGlobalScore = redisTemplate.opsForZSet()
                    .score(globalConnectionsKey, globalMember);

            // Wait briefly so the timestamp changes
            Thread.sleep(1100);

            // Send heartbeat
            // Send heartbeat
            boolean result = presenceRepository.heartbeat(
                    42L,
                    connectionId
            );

            // Capture updated values
            Long updatedTtl = redisTemplate.getExpire(connectionKey);

            Double updatedScore = redisTemplate.opsForZSet()
                    .score(userConnectionsKey, connectionId);

            Double updatedGlobalScore = redisTemplate.opsForZSet()
                    .score(globalConnectionsKey, globalMember);

            // Verify heartbeat succeeded
            assertTrue(result);

            // Verify user Sorted Set score increased
            assertNotNull(initialScore);
            assertNotNull(updatedScore);
            assertTrue(updatedScore > initialScore);

            // Verify connection TTL
            assertNotNull(initialTtl);
            assertNotNull(updatedTtl);
            assertTrue(updatedTtl > 0);
            assertTrue(updatedTtl <= 60);

            // Verify global index exists
            assertNotNull(initialGlobalScore);
            assertNotNull(updatedGlobalScore);

            // Verify global expiry score was refreshed
            assertTrue(updatedGlobalScore > initialGlobalScore);
            assertTrue(updatedGlobalScore > System.currentTimeMillis());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test interrupted", e);

        } finally {
            redisTemplate.delete(connectionKey);

            redisTemplate.opsForZSet()
                    .remove(userConnectionsKey, connectionId);

            redisTemplate.opsForZSet()
                    .remove(globalConnectionsKey, globalMember);
        }
    }

    @Test
    void shouldRejectHeartbeatFromDifferentUser() {

        String connectionId = UUID.randomUUID().toString();

        PresenceConnection connection = new PresenceConnection(
                connectionId,
                42L,
                "session-S1",
                "server-A",
                Instant.now()
        );

        presenceRepository.registerConnection(connection);

        String connectionKey = "connection:" + connectionId;

        try {
            // Send heartbeat
            boolean result = presenceRepository.heartbeat(
                    43L,
                    connectionId
            );

            assertFalse(result);

            // Alice's connection should still belong to Alice.
            assertEquals(
                    "42",
                    redisTemplate.opsForHash().get(connectionKey, "userId")
            );

        } finally {
            redisTemplate.delete(connectionKey);

            redisTemplate.opsForZSet()
                    .remove("user:42:connections", connectionId);

            redisTemplate.opsForZSet()
                    .remove("presence:connections", "42:" + connectionId);
        }
    }

    @Test
    void shouldRejectHeartbeatForMissingConnection() {

        String connectionId = UUID.randomUUID().toString();

        // Send heartbeat
        boolean result = presenceRepository.heartbeat(
                42L,
                connectionId
        );

        assertFalse(result);

        assertFalse(
                Boolean.TRUE.equals(
                        redisTemplate.hasKey("connection:" + connectionId)
                )
        );

        assertNull(
                redisTemplate.opsForZSet()
                        .score("user:42:connections", connectionId)
        );
    }

    @Test
    void shouldDisconnectConnectionSuccessfully() {

        String connectionId = UUID.randomUUID().toString();

        PresenceConnection connection = new PresenceConnection(
                connectionId,
                42L,
                "session-S1",
                "server-A",
                Instant.now()
        );

        presenceRepository.registerConnection(connection);

        String connectionKey = "connection:" + connectionId;
        String userConnectionsKey = "user:42:connections";

        try {
            boolean result = presenceRepository.disconnect(
                    42L,
                    connectionId,
                    "server-A"
            );

            assertTrue(result);

            // Connection Hash should be deleted.
            assertFalse(
                    Boolean.TRUE.equals(redisTemplate.hasKey(connectionKey))
            );

            // Connection should be removed from the Sorted Set.
            assertNull(
                    redisTemplate.opsForZSet()
                            .score(userConnectionsKey, connectionId)
            );
            // Global index entry should also be removed.
            assertNull(
                    redisTemplate.opsForZSet()
                            .score(
                                    "presence:connections",
                                    "42:" + connectionId
                            )
            );

        } finally {
            redisTemplate.delete(connectionKey);
            redisTemplate.opsForZSet()
                    .remove(userConnectionsKey, connectionId);
            redisTemplate.opsForZSet()
                    .remove(
                            "presence:connections",
                            "42:" + connectionId
                    );
        }
    }

    @Test
    void shouldRejectDisconnectFromDifferentServer() {

        String connectionId = UUID.randomUUID().toString();

        PresenceConnection connection = new PresenceConnection(
                connectionId,
                42L,
                "session-S1",
                "server-A",
                Instant.now()
        );

        presenceRepository.registerConnection(connection);

        String connectionKey = "connection:" + connectionId;
        String userConnectionsKey = "user:42:connections";

        try {
            boolean result = presenceRepository.disconnect(
                    42L,
                    connectionId,
                    "server-B"
            );

            assertFalse(result);

            // Hash must remain.
            assertTrue(
                    Boolean.TRUE.equals(redisTemplate.hasKey(connectionKey))
            );

            // Sorted Set entry must remain.
            assertNotNull(
                    redisTemplate.opsForZSet()
                            .score(userConnectionsKey, connectionId)
            );
            // Global index entry must remain untouched.
            assertNotNull(
                    redisTemplate.opsForZSet()
                            .score(
                                    "presence:connections",
                                    "42:" + connectionId
                            )
            );

        } finally {
            redisTemplate.delete(connectionKey);
            redisTemplate.opsForZSet()
                    .remove(userConnectionsKey, connectionId);
            redisTemplate.opsForZSet()
                    .remove(
                            "presence:connections",
                            "42:" + connectionId
                    );
        }
    }

    @Test
    void shouldPreserveOtherConnectionsWhenOneDeviceDisconnects() {
        redisTemplate.delete("user:42:connections");
        String laptopConnectionId = UUID.randomUUID().toString();
        String phoneConnectionId = UUID.randomUUID().toString();

        PresenceConnection laptop = new PresenceConnection(
                laptopConnectionId,
                42L,
                "session-laptop",
                "server-A",
                Instant.now()
        );

        PresenceConnection phone = new PresenceConnection(
                phoneConnectionId,
                42L,
                "session-phone",
                "server-B",
                Instant.now()
        );

        String laptopKey = "connection:" + laptopConnectionId;
        String phoneKey = "connection:" + phoneConnectionId;
        String userConnectionsKey = "user:42:connections";

        try {
            presenceRepository.registerConnection(laptop);
            presenceRepository.registerConnection(phone);

            assertTrue(
                    presenceRepository.disconnect(
                            42L,
                            laptopConnectionId,
                            "server-A"
                    )
            );

            // Laptop connection must be deleted.
            assertFalse(Boolean.TRUE.equals(redisTemplate.hasKey(laptopKey)));

            // Phone connection must remain.
            assertTrue(Boolean.TRUE.equals(redisTemplate.hasKey(phoneKey)));

            // Only the phone should remain in the Sorted Set.
            assertNull(
                    redisTemplate.opsForZSet()
                            .score(userConnectionsKey, laptopConnectionId)
            );

            assertNotNull(
                    redisTemplate.opsForZSet()
                            .score(userConnectionsKey, phoneConnectionId)
            );
            System.out.println(
                    "Remaining connections: " +
                            redisTemplate.opsForZSet().range(
                                    userConnectionsKey, 0, -1
                            )
            );

            System.out.println(
                    "Laptop connection exists: " +
                            redisTemplate.hasKey(laptopKey)
            );

            System.out.println(
                    "Phone connection exists: " +
                            redisTemplate.hasKey(phoneKey)
            );
            assertEquals(
                    1L,
                    redisTemplate.opsForZSet().zCard(userConnectionsKey)
            );

        } finally {
            redisTemplate.delete(laptopKey);
            redisTemplate.delete(phoneKey);

            redisTemplate.opsForZSet().remove(
                    userConnectionsKey,
                    laptopConnectionId,
                    phoneConnectionId
            );
        }
    }

    @Test
    void shouldReturnOfflineWhenUserHasNoConnections() {

        Long userId = 9001L;

        String userConnectionsKey =
                "user:" + userId + ":connections";

        try {
            redisTemplate.delete(userConnectionsKey);

            boolean result = presenceRepository.isUserOnline(userId);

            assertFalse(result);

        } finally {
            redisTemplate.delete(userConnectionsKey);
        }
    }

    @Test
    void shouldReturnOnlineWhenUserHasValidConnection() {

        Long userId = 9002L;

        String connectionId = UUID.randomUUID().toString();

        PresenceConnection connection = new PresenceConnection(
                connectionId,
                userId,
                "session-S1",
                "server-A",
                Instant.now()
        );

        String connectionKey = "connection:" + connectionId;
        String userConnectionsKey =
                "user:" + userId + ":connections";

        try {
            presenceRepository.registerConnection(connection);

            boolean result = presenceRepository.isUserOnline(userId);

            assertTrue(result);

            assertTrue(
                    Boolean.TRUE.equals(redisTemplate.hasKey(connectionKey))
            );

        } finally {
            redisTemplate.delete(connectionKey);
            redisTemplate.delete(userConnectionsKey);
        }
    }

    @Test
    void shouldRemoveStaleConnectionsAndReturnOnline() {

        Long userId = 9003L;

        String staleConnectionId = UUID.randomUUID().toString();
        String validConnectionId = UUID.randomUUID().toString();

        String userConnectionsKey =
                "user:" + userId + ":connections";

        String validConnectionKey =
                "connection:" + validConnectionId;

        try {
            // Create a stale Sorted Set entry without its Hash.
            redisTemplate.opsForZSet().add(
                    userConnectionsKey,
                    staleConnectionId,
                    Instant.now().toEpochMilli()
            );

            // Register one genuine connection.
            PresenceConnection validConnection = new PresenceConnection(
                    validConnectionId,
                    userId,
                    "session-S1",
                    "server-A",
                    Instant.now()
            );

            presenceRepository.registerConnection(validConnection);

            boolean result = presenceRepository.isUserOnline(userId);

            assertTrue(result);

            // Stale entry should be removed.
            assertNull(
                    redisTemplate.opsForZSet()
                            .score(userConnectionsKey, staleConnectionId)
            );

            // Valid entry should remain.
            assertNotNull(
                    redisTemplate.opsForZSet()
                            .score(userConnectionsKey, validConnectionId)
            );

        } finally {
            redisTemplate.delete(validConnectionKey);
            redisTemplate.delete(userConnectionsKey);
        }
    }

    @Test
    void shouldFindValidConnectionBeyondFirstBatch() {

        Long userId = 9004L;

        String userConnectionsKey =
                "user:" + userId + ":connections";

        String validConnectionId = UUID.randomUUID().toString();
        String validConnectionKey = "connection:" + validConnectionId;

        try {
            // Insert 101 stale connections.
            for (int i = 1; i <= 101; i++) {
                redisTemplate.opsForZSet().add(
                        userConnectionsKey,
                        UUID.randomUUID().toString(),
                        i
                );
            }

            // Insert one valid connection with a higher score.
            PresenceConnection validConnection = new PresenceConnection(
                    validConnectionId,
                    userId,
                    "session-S1",
                    "server-A",
                    Instant.now()
            );

            presenceRepository.registerConnection(validConnection);

            boolean result = presenceRepository.isUserOnline(userId);

            assertTrue(result);

            // All stale entries should have been removed.
            assertEquals(
                    1L,
                    redisTemplate.opsForZSet().zCard(userConnectionsKey)
            );

            // The valid connection should remain.
            assertNotNull(
                    redisTemplate.opsForZSet()
                            .score(userConnectionsKey, validConnectionId)
            );

        } finally {
            redisTemplate.delete(validConnectionKey);
            redisTemplate.delete(userConnectionsKey);
        }
    }
    @Test
    void shouldReturnOfflineWhenAllConnectionsAreStale() {

        Long userId = 9005L;

        String userConnectionsKey =
                "user:" + userId + ":connections";

        try {
            // Insert 250 stale connection IDs.
            for (int i = 1; i <= 250; i++) {
                redisTemplate.opsForZSet().add(
                        userConnectionsKey,
                        UUID.randomUUID().toString(),
                        i
                );
            }

            // Verify that all 250 entries exist.
            assertEquals(
                    250L,
                    redisTemplate.opsForZSet().zCard(userConnectionsKey)
            );

            // No corresponding connection Hashes exist.
            boolean result = presenceRepository.isUserOnline(userId);

            // User must be offline.
            assertFalse(result);

            // All stale entries must have been removed.
            assertEquals(
                    0L,
                    redisTemplate.opsForZSet().zCard(userConnectionsKey)
            );

        } finally {
            redisTemplate.delete(userConnectionsKey);
        }
    }
    @Test
    void shouldReconcileExpiredConnectionsInBatches() {

        long currentTime = System.currentTimeMillis();

        String globalConnectionsKey = "presence:connections";
        redisTemplate.delete(globalConnectionsKey);

        try {
            // Create 250 expired connections.
            for (int i = 1; i <= 250; i++) {

                String connectionId = "stale-" + i;
                Long userId = 9006L + i;

                String globalMember = userId + ":" + connectionId;

                redisTemplate.opsForZSet().add(
                        globalConnectionsKey,
                        globalMember,
                        currentTime - 10000
                );

                redisTemplate.opsForZSet().add(
                        "user:" + userId + ":connections",
                        connectionId,
                        currentTime - 10000
                );
            }

            // First execution: remove maximum 100.
            Long firstBatch =
                    presenceRepository.reconcileExpiredConnections(currentTime);

            assertEquals(100L, firstBatch);

            assertEquals(
                    150L,
                    redisTemplate.opsForZSet().zCard(globalConnectionsKey)
            );

            // Second execution: remove another 100.
            Long secondBatch =
                    presenceRepository.reconcileExpiredConnections(currentTime);

            assertEquals(100L, secondBatch);

            assertEquals(
                    50L,
                    redisTemplate.opsForZSet().zCard(globalConnectionsKey)
            );

            // Third execution: remove remaining 50.
            Long thirdBatch =
                    presenceRepository.reconcileExpiredConnections(currentTime);

            assertEquals(50L, thirdBatch);

            assertEquals(
                    0L,
                    redisTemplate.opsForZSet().zCard(globalConnectionsKey)
            );

        } finally {
            redisTemplate.delete(globalConnectionsKey);

            for (int i = 1; i <= 250; i++) {
                redisTemplate.delete("user:" + (9006L + i) + ":connections");
            }
        }
    }
    @Test
    void shouldPreserveActiveConnectionsDuringReconciliation() {

        long now = System.currentTimeMillis();

        Long userId = 9010L;

        String expiredId = UUID.randomUUID().toString();
        String activeId = UUID.randomUUID().toString();

        String userKey = "user:" + userId + ":connections";
        String globalKey = "presence:connections";
        // Isolate this test from previous Redis data.
        redisTemplate.delete(globalKey);
        redisTemplate.delete(userKey);

        try {
            // Expired connection: no Hash, expired global score.
            redisTemplate.opsForZSet().add(
                    userKey,
                    expiredId,
                    now - 10000
            );

            redisTemplate.opsForZSet().add(
                    globalKey,
                    userId + ":" + expiredId,
                    now - 10000
            );

            // Active connection.
            PresenceConnection active = new PresenceConnection(
                    activeId,
                    userId,
                    "session-active",
                    "server-A",
                    Instant.now()
            );

            presenceRepository.registerConnection(active);

            // Run reconciliation.
            Long removed = presenceRepository
                    .reconcileExpiredConnections(now);

            assertEquals(1L, removed);

            // Expired connection removed.
            assertNull(
                    redisTemplate.opsForZSet()
                            .score(userKey, expiredId)
            );

            // Active connection preserved.
            assertNotNull(
                    redisTemplate.opsForZSet()
                            .score(userKey, activeId)
            );

            assertNotNull(
                    redisTemplate.opsForZSet()
                            .score(globalKey, userId + ":" + activeId)
            );

        } finally {
            redisTemplate.delete("connection:" + activeId);
            redisTemplate.delete(userKey);

            redisTemplate.opsForZSet().remove(
                    globalKey,
                    userId + ":" + expiredId,
                    userId + ":" + activeId
            );
        }
    }
    @Autowired
    private SessionRevocationPublisher sessionRevocationPublisher;

    @Test
    void shouldPublishSessionRevocationEvent() {

        SessionRevokedEvent event = new SessionRevokedEvent(
                42L,
                "session-S1"
        );

        assertDoesNotThrow(() ->
                sessionRevocationPublisher.publish(event)
        );
    }
}
