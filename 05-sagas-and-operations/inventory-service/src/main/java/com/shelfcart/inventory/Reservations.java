package com.shelfcart.inventory;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
class Reservations {
    static class OutOfStock extends RuntimeException {
        OutOfStock(long bookId) {
            super("Not enough stock for book " + bookId);
        }
    }

    static class NotOwner extends RuntimeException {
        NotOwner() {
            super("The monolith still owns stock");
        }
    }

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final boolean owner;

    Reservations(JdbcClient jdbc, JsonMapper json,
            @Value("${shelfcart.stock-owner}") String stockOwner) {
        this.jdbc = jdbc;
        this.json = json;
        this.owner = stockOwner.equals("service");
    }

    /** Safe to repeat: the caller chooses the id and a second call changes nothing. */
    @Transactional
    public void reserve(UUID id, Map<Long, Integer> items) {
        requireOwnership();
        int first = jdbc.sql("""
                insert into reservations (reservation_id, status) values (?, 'RESERVED')
                on conflict do nothing
                """).param(id).update();
        if (first == 0) {
            return;
        }
        new TreeMap<>(items).forEach((bookId, quantity) -> {
            int updated = jdbc.sql("""
                    update stock set quantity = quantity - ?
                    where book_id = ? and quantity >= ?
                    """).params(quantity, bookId, quantity).update();
            if (updated == 0) {
                throw new OutOfStock(bookId);
            }
            jdbc.sql("insert into reservation_lines values (?, ?, ?)")
                    .params(id, bookId, quantity).update();
        });
        publish(id, "StockReserved", items);
    }

    /**
     * Also safe to repeat. If the release arrives before the reservation (a slow
     * network), it leaves a RELEASED marker so the late reservation does nothing.
     */
    @Transactional
    public void release(UUID id) {
        requireOwnership();
        int unseen = jdbc.sql("""
                insert into reservations (reservation_id, status) values (?, 'RELEASED')
                on conflict do nothing
                """).param(id).update();
        if (unseen == 1) {
            return;
        }
        int changed = jdbc.sql("""
                update reservations set status = 'RELEASED'
                where reservation_id = ? and status = 'RESERVED'
                """).param(id).update();
        if (changed == 0) {
            return;
        }
        jdbc.sql("""
                update stock s set quantity = s.quantity + l.quantity
                from reservation_lines l
                where l.reservation_id = ? and l.book_id = s.book_id
                """).param(id).update();
        publish(id, "StockReleased", Map.of());
    }

    int quantity(long bookId) {
        return jdbc.sql("select quantity from stock where book_id = ?")
                .param(bookId).query(Integer.class).single();
    }

    // Written in the same transaction as the business change: both happen or neither.
    private void publish(UUID id, String type, Map<Long, Integer> items) {
        jdbc.sql("insert into outbox (aggregate_id, type, payload) values (?, ?, ?)")
                .params(id.toString(), type, json.writeValueAsString(
                        Map.of("reservationId", id, "type", type, "items", items)))
                .update();
    }

    private void requireOwnership() {
        if (!owner) {
            throw new NotOwner();
        }
    }
}
