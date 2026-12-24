package com.shelfcart.repository;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SalesReportRepository {
    public record SalesRow(String title, String customer, long copies, BigDecimal revenue) { }

    private final JdbcClient jdbc;

    public SalesReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // One query across four tables that belong to three different business areas.
    public List<SalesRow> salesByTitleAndCustomer() {
        return jdbc.sql("""
                select b.title as title, c.name as customer,
                       sum(l.quantity) as copies,
                       sum(l.quantity * l.unit_price) as revenue
                from order_lines l
                join orders o on o.id = l.order_id
                join books b on b.id = l.book_id
                join customers c on c.id = o.customer_id
                group by b.title, c.name
                order by b.title, c.name
                """)
            .query(SalesRow.class)
            .list();
    }
}
