package com.shelfcart.orders;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.modulith.events.Externalized;

/**
 * Carries everything a listener needs, so that nobody has to call back into orders.
 * It is also published to Kafka, which makes it a public contract.
 */
@Externalized("shelfcart.orders.placed::#{#this.orderId().toString()}")
public record OrderPlaced(Long orderId, String customerEmail, String customerName,
        BigDecimal total, List<Line> lines) {

    public record Line(Long bookId, String title, int quantity, BigDecimal unitPrice) { }
}
