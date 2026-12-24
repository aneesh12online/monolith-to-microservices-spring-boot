package com.shelfcart.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = "shelfcart.stock-owner=service")
@Testcontainers
class ReservationTest {
    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Container @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.3.0");

    @Autowired Reservations reservations;
    @Autowired JdbcClient jdbc;

    @BeforeEach
    void reset() {
        jdbc.sql("truncate reservation_lines, reservations, outbox, stock restart identity")
                .update();
        jdbc.sql("insert into stock (book_id, quantity) values (1, 10), (2, 1)").update();
    }

    @Test
    void repeatingAReservationTakesStockOnce() {
        UUID id = UUID.randomUUID();
        reservations.reserve(id, Map.of(1L, 3));
        reservations.reserve(id, Map.of(1L, 3));
        assertThat(reservations.quantity(1)).isEqualTo(7);

        reservations.release(id);
        reservations.release(id);
        assertThat(reservations.quantity(1)).isEqualTo(10);
    }

    @Test
    void aFailedReservationLeavesNoTraceAndNoEvent() {
        assertThatThrownBy(() -> reservations.reserve(UUID.randomUUID(), Map.of(1L, 1, 2L, 5)))
                .hasMessageContaining("book 2");
        assertThat(reservations.quantity(1)).isEqualTo(10);
        assertThat(count("outbox")).isZero();
    }

    @Test
    void releaseThatOvertakesItsReservationWins() {
        UUID id = UUID.randomUUID();
        reservations.release(id);
        reservations.reserve(id, Map.of(1L, 3));
        assertThat(reservations.quantity(1)).isEqualTo(10);
    }

    @Test
    void theOutboxIsDrained() {
        reservations.reserve(UUID.randomUUID(), Map.of(1L, 1));
        await().untilAsserted(() ->
                assertThat(count("outbox where published_at is not null")).isEqualTo(1));
    }

    private int count(String from) {
        return jdbc.sql("select count(*) from " + from).query(Integer.class).single();
    }
}
