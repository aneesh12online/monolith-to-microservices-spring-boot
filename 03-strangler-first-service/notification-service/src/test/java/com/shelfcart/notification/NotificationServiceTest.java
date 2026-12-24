package com.shelfcart.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Consumer side of the contract, plus the duplicate delivery every consumer must survive. */
@SpringBootTest
@Testcontainers
class NotificationServiceTest {
    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Container @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.3.0");

    @Autowired KafkaTemplate<Object, Object> template;
    @Autowired JdbcClient jdbc;

    @Test
    void handlesTheContractEventExactlyOnceInEffect() throws Exception {
        String contract = Files.readString(Path.of("../contracts/order-placed.json"));

        template.send("shelfcart.orders.placed", "1001", contract).get();
        template.send("shelfcart.orders.placed", "1001", contract).get();
        // A later marker proves both copies were consumed.
        template.send("shelfcart.orders.placed", "1001",
                contract.replace("\"orderId\": 1001", "\"orderId\": 1002")).get();

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(count()).isEqualTo(2));
        assertThat(jdbc.sql("select body from notifications where order_id = 1001")
                .query(String.class).single())
                .isEqualTo("Hi Ada, we charged 107.90 for order 1001.");
    }

    private int count() {
        return jdbc.sql("select count(*) from notifications").query(Integer.class).single();
    }
}
