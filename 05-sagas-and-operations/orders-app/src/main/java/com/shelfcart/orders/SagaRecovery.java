package com.shelfcart.orders;

import com.shelfcart.inventory.Inventory;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Releases stock held by requests that never finished. */
@Component
@EnableScheduling
class SagaRecovery {
    private static final Logger log = LoggerFactory.getLogger(SagaRecovery.class);

    private final SagaLog sagas;
    private final Inventory inventory;
    private final Duration timeout;

    SagaRecovery(SagaLog sagas, Inventory inventory,
            @Value("${shelfcart.saga.timeout:1m}") Duration timeout) {
        this.sagas = sagas;
        this.inventory = inventory;
        this.timeout = timeout;
    }

    @Scheduled(fixedDelayString = "${shelfcart.saga.sweep:30s}")
    void sweep() {
        for (var id : sagas.stuck(timeout)) {
            try {
                // Release first. If it fails the saga stays STARTED and is tried again.
                inventory.release(id);
                sagas.finish(id, "COMPENSATED");
            } catch (RuntimeException e) {
                log.warn("Could not compensate saga {}: {}", id, e.getMessage());
            }
        }
    }
}
