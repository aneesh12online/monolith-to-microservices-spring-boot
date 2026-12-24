package com.shelfcart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** A request that died half way leaves a STARTED saga. Something has to clean it up. */
@SpringBootTest(properties = {"shelfcart.inventory.authenticate=false",
        "shelfcart.saga.timeout=1s", "shelfcart.saga.sweep=500ms"})
@Import(Containers.class)
class SagaRecoveryTest {
    @DynamicPropertySource
    static void inventory(DynamicPropertyRegistry registry) {
        registry.add("shelfcart.inventory.url", FakeInventory::url);
    }

    @Autowired JdbcClient jdbc;

    @Test
    void abandonedSagasAreCompensated() {
        UUID abandoned = UUID.randomUUID();
        jdbc.sql("""
                insert into order_sagas (id, state, started_at)
                values (?, 'STARTED', now() - interval '1 hour')
                """).param(abandoned).update();

        await().untilAsserted(() -> assertThat(jdbc
                .sql("select state from order_sagas where id = ?")
                .param(abandoned).query(String.class).single())
                .isEqualTo("COMPENSATED"));
    }
}
