package com.shelfcart.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock")
public class Stock {
    @Id @Column(name = "book_id") private Long bookId;
    private int quantity;

    public void remove(int amount) {
        if (amount > quantity) {
            throw new IllegalStateException("Not enough stock for book " + bookId);
        }
        quantity -= amount;
    }

    public Long getBookId() { return bookId; }
    public int getQuantity() { return quantity; }
}
