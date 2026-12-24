package com.shelfcart.orders;

import java.math.BigDecimal;
import java.util.List;

public record OrderSummary(Long id, String customerEmail, String status,
        BigDecimal total, List<Line> lines) {

    public record Line(String title, int quantity, BigDecimal unitPrice) { }

    static OrderSummary of(Order o) {
        return new OrderSummary(o.id, o.customerEmail, o.status, o.total,
                o.lines.stream().map(l -> new Line(l.title, l.quantity, l.unitPrice)).toList());
    }
}
