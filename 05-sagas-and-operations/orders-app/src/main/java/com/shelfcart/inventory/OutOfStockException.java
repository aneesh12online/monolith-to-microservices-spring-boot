package com.shelfcart.inventory;

public class OutOfStockException extends RuntimeException {
    OutOfStockException(String message) {
        super(message);
    }
}
