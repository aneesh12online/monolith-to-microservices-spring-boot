package com.shelfcart.notifications;

import com.shelfcart.orders.OrderPlaced;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** The old implementation. Switching it off is the last step of the extraction. */
@Component
@ConditionalOnBooleanProperty(name = "shelfcart.notifications.local-enabled", matchIfMissing = true)
class OrderConfirmation {
    private final JdbcClient jdbc;

    OrderConfirmation(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Runs after the order has committed, in its own thread and transaction.
    @ApplicationModuleListener
    void on(OrderPlaced event) {
        jdbc.sql("""
                insert into notification_log (customer_email, subject, body, sent_at)
                values (?, ?, ?, now())
                """)
            .params(event.customerEmail(),
                    "Order " + event.orderId() + " confirmed",
                    "Hi " + event.customerName() + ", we charged " + event.total()
                            + " for order " + event.orderId() + ".")
            .update();
    }
}
