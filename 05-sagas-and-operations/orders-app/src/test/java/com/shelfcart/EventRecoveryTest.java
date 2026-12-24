package com.shelfcart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.shelfcart.orders.Orders;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.modulith.events.IncompleteEventPublications;

/** Breaks a listener on purpose and shows that the event is not lost. */
@SpringBootTest(properties = "shelfcart.inventory.authenticate=false")
@Import(Containers.class)
class EventRecoveryTest {
    @DynamicPropertySource
    static void inventory(DynamicPropertyRegistry registry) {
        registry.add("shelfcart.inventory.url", FakeInventory::url);
    }

    @Autowired Orders orders;
    @Autowired JdbcClient jdbc;
    @Autowired IncompleteEventPublications incomplete;

    @Test
    void aFailedListenerCanBeRetried() {
        jdbc.sql("alter table notification_log rename to notification_log_gone").update();
        orders.place(1L, Map.of(1L, 1));
        await().until(() -> pendingNotifications() == 1);
        // Give the failed attempt time to be recorded as failed.
        await().until(() -> count("event_publication where status = 'FAILED'") >= 1);

        jdbc.sql("alter table notification_log_gone rename to notification_log").update();
        incomplete.resubmitIncompletePublications(publication -> true);

        await().untilAsserted(() -> assertThat(count("notification_log")).isEqualTo(1));
        await().until(() -> pendingNotifications() == 0);
    }

    private int pendingNotifications() {
        return count("event_publication where completion_date is null "
                + "and listener_id like '%OrderConfirmation%'");
    }

    private int count(String from) {
        return jdbc.sql("select count(*) from " + from).query(Integer.class).single();
    }
}
