package com.shelfcart.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Component
class OrderPlacedListener {
    enum Delivery { SHADOW, LIVE }

    private static final Logger log = LoggerFactory.getLogger(OrderPlacedListener.class);

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Delivery delivery;

    OrderPlacedListener(JdbcClient jdbc, JsonMapper json,
            @Value("${shelfcart.delivery:shadow}") Delivery delivery) {
        this.jdbc = jdbc;
        this.json = json;
        this.delivery = delivery;
    }

    @KafkaListener(topics = "shelfcart.orders.placed")
    @Transactional
    void on(String payload) {
        OrderPlaced event = json.readValue(payload, OrderPlaced.class);
        String subject = "Order " + event.orderId() + " confirmed";
        String body = "Hi " + event.customerName() + ", we charged " + event.total()
                + " for order " + event.orderId() + ".";
        // Kafka delivers at least once. The primary key turns a repeat into a no-op.
        int inserted = jdbc.sql("""
                insert into notifications (order_id, customer_email, subject, body, status)
                values (?, ?, ?, ?, ?)
                on conflict (order_id) do nothing
                """)
            .params(event.orderId(), event.customerEmail(), subject, body, delivery.name())
            .update();
        if (inserted == 1 && delivery == Delivery.LIVE) {
            log.info("Sending '{}' to {}", subject, event.customerEmail());
        }
    }
}
