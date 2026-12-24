package com.shelfcart.reporting;

import com.shelfcart.orders.OrderPlaced;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class SalesFacts {
    private final JdbcClient jdbc;

    SalesFacts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // "on conflict do nothing" makes a redelivered event harmless.
    @ApplicationModuleListener
    void on(OrderPlaced event) {
        event.lines().forEach(line -> jdbc.sql("""
                insert into sales_facts (order_id, title, customer_name, quantity, revenue)
                values (?, ?, ?, ?, ?)
                on conflict (order_id, title) do nothing
                """)
            .params(event.orderId(), line.title(), event.customerName(), line.quantity(),
                    line.unitPrice().multiply(java.math.BigDecimal.valueOf(line.quantity())))
            .update());
    }
}
