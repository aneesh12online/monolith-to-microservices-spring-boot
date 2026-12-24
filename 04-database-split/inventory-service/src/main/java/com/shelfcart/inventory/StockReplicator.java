package com.shelfcart.inventory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Keeps our stock table in step with the monolith's while the monolith still owns it. */
@Component
@ConditionalOnProperty(name = "shelfcart.stock-owner", havingValue = "monolith")
class StockReplicator {
    private final JdbcClient jdbc;
    private final JsonMapper json;

    StockReplicator(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @KafkaListener(topics = "shelfcart.cdc.public.stock")
    void on(String message) {
        if (message == null) {
            return; // the tombstone that follows a delete
        }
        JsonNode change = json.readTree(message);
        long lsn = change.path("source").path("lsn").asLong();
        if (change.path("op").asString().equals("d")) {
            jdbc.sql("delete from stock where book_id = ? and source_lsn <= ?")
                    .params(change.path("before").path("book_id").asLong(), lsn)
                    .update();
            return;
        }
        JsonNode row = change.path("after");
        // "<=" lets a redelivery through harmlessly and keeps older changes out.
        jdbc.sql("""
                insert into stock (book_id, quantity, source_lsn) values (?, ?, ?)
                on conflict (book_id) do update
                  set quantity = excluded.quantity, source_lsn = excluded.source_lsn
                  where stock.source_lsn <= excluded.source_lsn
                """)
            .params(row.path("book_id").asLong(), row.path("quantity").asInt(), lsn)
            .update();
    }
}
