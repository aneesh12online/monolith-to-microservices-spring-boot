package com.shelfcart.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * The whole pipeline for real: the monolith's database, Debezium running in Kafka
 * Connect, Kafka, and the new service with its own database.
 */
@SpringBootTest
class CdcMigrationTest {
    static final Network network = Network.newNetwork();

    static final PostgreSQLContainer monolithDb = new PostgreSQLContainer("postgres:18-alpine")
            .withNetwork(network)
            .withNetworkAliases("postgres")
            .withDatabaseName("shelfcart")
            .withUsername("shelfcart")
            .withPassword("shelfcart")
            .withCommand("postgres", "-c", "wal_level=logical");

    @ServiceConnection
    static final PostgreSQLContainer serviceDb = new PostgreSQLContainer("postgres:18-alpine");

    @ServiceConnection
    static final KafkaContainer kafka = new KafkaContainer("apache/kafka:4.3.0")
            .withNetwork(network)
            .withListener("kafka:19092");

    static final GenericContainer<?> connect = new GenericContainer<>("apache/kafka:4.3.0")
            .withNetwork(network)
            .withCopyFileToContainer(
                    MountableFile.forHostPath(Path.of("target/connect-plugins")),
                    "/opt/connect-plugins")
            .withCopyFileToContainer(MountableFile.forHostPath(
                    Path.of("../connect/connect.properties")), "/tmp/connect.properties")
            .withCopyFileToContainer(MountableFile.forHostPath(
                    Path.of("../connect/stock-connector.properties")), "/tmp/stock.properties")
            .withCommand("/opt/kafka/bin/connect-standalone.sh",
                    "/tmp/connect.properties", "/tmp/stock.properties")
            .waitingFor(Wait.forLogMessage(".*Starting streaming.*", 1)
                    .withStartupTimeout(Duration.ofMinutes(3)));

    static final JdbcClient monolith;

    static {
        monolithDb.start();
        serviceDb.start();
        kafka.start();
        monolith = JdbcClient.create(new DriverManagerDataSource(
                monolithDb.getJdbcUrl(), "shelfcart", "shelfcart"));
        monolith.sql("create table stock (book_id bigint primary key, quantity int not null)")
                .update();
        // Rows that exist before the connector starts arrive through its snapshot.
        monolith.sql("insert into stock values (1, 20), (2, 5), (3, 100)").update();
        connect.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("shelfcart.stock-owner", () -> "monolith");
    }

    @AfterAll
    static void stop() {
        connect.stop();
    }

    @Autowired JdbcClient service;

    @Test
    void copiesExistingRowsThenFollowsChangesAndCanGoBack() {
        var reconciliation = new Reconciliation(monolith, service);
        settle(reconciliation);

        monolith.sql("update stock set quantity = 17 where book_id = 1").update();
        monolith.sql("insert into stock values (4, 8)").update();
        monolith.sql("delete from stock where book_id = 2").update();
        settle(reconciliation);

        // Simulate the service taking writes after a cutover, then rolling back.
        service.sql("update stock set quantity = 90 where book_id = 3").update();
        assertThat(reconciliation.mismatches())
                .containsExactly(new Reconciliation.Mismatch(3, 100, 90));
        reconciliation.copyBack();
        settle(reconciliation);
    }

    private void settle(Reconciliation reconciliation) {
        await().atMost(Duration.ofSeconds(60))
                .untilAsserted(() -> assertThat(reconciliation.mismatches()).isEmpty());
    }
}
