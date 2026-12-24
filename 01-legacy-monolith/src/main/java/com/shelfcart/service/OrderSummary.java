package com.shelfcart.service;

import com.shelfcart.domain.Order;
import java.math.BigDecimal;
import java.util.List;

public record OrderSummary(Long id, String customerEmail, String status,
        BigDecimal total, List<Line> lines) {

    public record Line(String title, int quantity, BigDecimal unitPrice) { }

    public static OrderSummary of(Order o) {
        return new OrderSummary(o.getId(), o.getCustomer().getEmail(), o.getStatus().name(),
                o.getTotal(), o.getLines().stream()
                        .map(l -> new Line(l.getBook().getTitle(), l.getQuantity(), l.getUnitPrice()))
                        .toList());
    }
}
