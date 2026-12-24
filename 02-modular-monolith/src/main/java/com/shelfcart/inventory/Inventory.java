package com.shelfcart.inventory;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Inventory {
    private final JdbcClient jdbc;

    Inventory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Takes the books off the shelf, or throws and takes nothing. */
    @Transactional
    public void reserve(Map<Long, Integer> items) {
        // A stable order avoids deadlocks between concurrent orders.
        new TreeMap<>(items).forEach((bookId, quantity) -> {
            int updated = jdbc.sql("""
                    update stock set quantity = quantity - :q
                    where book_id = :id and quantity >= :q
                    """)
                .param("q", quantity).param("id", bookId)
                .update();
            if (updated == 0) {
                throw new OutOfStockException(bookId);
            }
        });
    }

    public int quantity(Long bookId) {
        return jdbc.sql("select quantity from stock where book_id = ?")
                .param(bookId).query(Integer.class).optional()
                .orElseThrow(() -> new NoSuchElementException("No stock for " + bookId));
    }
}
