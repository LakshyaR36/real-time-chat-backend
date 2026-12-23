package com.lakshya.chat.presence;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class PresenceReconciliationService {

    private final PresenceRepository presenceRepository;

    public PresenceReconciliationService(
            PresenceRepository presenceRepository
    ) {
        this.presenceRepository = presenceRepository;
    }

    @Scheduled(fixedDelay = 30_000)
    public void reconcile() {

        long currentTime = System.currentTimeMillis();

        Long removed;

        do {
            removed = presenceRepository
                    .reconcileExpiredConnections(currentTime);

        } while (removed != null && removed == 100L);
    }
}