package com.shelfcart.customers;

import java.util.NoSuchElementException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class Customers {
    public record Customer(Long id, String email, String name) { }

    private final JdbcClient jdbc;

    Customers(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Customer customer(Long id) {
        return jdbc.sql("select id, email, name from customers where id = ?")
                .param(id).query(Customer.class).optional()
                .orElseThrow(() -> new NoSuchElementException("No customer " + id));
    }
}
