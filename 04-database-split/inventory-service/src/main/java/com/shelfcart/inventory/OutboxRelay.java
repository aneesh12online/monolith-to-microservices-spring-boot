package com.shelfcart.inventory;

import java.util.concurrent.ExecutionException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Sends outbox rows to Kafka, in order, at least once. */
@Component
class OutboxRelay {
    record Row(long id, String aggregateId, String payload) { }

    private final JdbcClient jdbc;
    private final KafkaTemplate<Object, Object> kafka;

    OutboxRelay(JdbcClient jdbc, KafkaTemplate<Object, Object> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${shelfcart.outbox-delay:500ms}")
    @Transactional
    public void relay() throws InterruptedException, ExecutionException {
        // One relay at a time: the lock is released when this transaction ends.
        boolean mine = jdbc.sql("select pg_try_advisory_xact_lock(4711)")
                .query(Boolean.class).single();
        if (!mine) {
            return;
        }
        var rows = jdbc.sql("""
                select id, aggregate_id, payload from outbox
                where published_at is null order by id limit 100
                """).query(Row.class).list();
        for (Row row : rows) {
            // Wait for the broker. If this throws, the row stays unsent and is retried.
            kafka.send("shelfcart.inventory.events", row.aggregateId(), row.payload()).get();
            jdbc.sql("update outbox set published_at = now() where id = ?")
                    .param(row.id()).update();
        }
    }
}
