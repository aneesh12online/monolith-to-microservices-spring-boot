package com.shelfcart.inventory;

public class OutOfStockException extends RuntimeException {
    OutOfStockException(Long bookId) {
        super("Not enough stock for book " + bookId);
    }
}
