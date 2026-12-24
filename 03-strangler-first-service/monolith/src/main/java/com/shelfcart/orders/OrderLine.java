package com.shelfcart.orders;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "order_lines")
class OrderLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    Long bookId;
    String title;
    int quantity;
    BigDecimal unitPrice;

    protected OrderLine() { }

    OrderLine(Long bookId, String title, int quantity, BigDecimal unitPrice) {
        this.bookId = bookId;
        this.title = title;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }
}
