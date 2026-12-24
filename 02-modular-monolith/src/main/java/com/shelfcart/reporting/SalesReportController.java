package com.shelfcart.reporting;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SalesReportController {
    record SalesRow(String title, String customer, long copies, BigDecimal revenue) { }

    private final JdbcClient jdbc;

    SalesReportController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/reports/sales")
    List<SalesRow> sales() {
        return jdbc.sql("""
                select title, customer_name as customer,
                       sum(quantity) as copies, sum(revenue) as revenue
                from sales_facts
                group by title, customer_name
                order by title, customer_name
                """)
            .query(SalesRow.class)
            .list();
    }
}
