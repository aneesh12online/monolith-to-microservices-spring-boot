package com.shelfcart.orders;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** What we were in the middle of, written down so that a crash cannot hide it. */
@Component
class SagaLog {
    private final JdbcClient jdbc;

    SagaLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void started(UUID id) {
        jdbc.sql("insert into order_sagas (id, state, started_at) values (?, 'STARTED', now())")
                .param(id).update();
    }

    /** Returns false if someone else already finished this saga. */
    boolean finish(UUID id, String state) {
        return jdbc.sql("update order_sagas set state = ? where id = ? and state = 'STARTED'")
                .params(state, id).update() == 1;
    }

    List<UUID> stuck(Duration olderThan) {
        return jdbc.sql("select id from order_sagas where state = 'STARTED' and started_at < ?")
                .param(Instant.now().minus(olderThan).atOffset(ZoneOffset.UTC))
                .query(UUID.class).list();
    }
}
