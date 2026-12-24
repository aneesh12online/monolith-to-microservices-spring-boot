package com.shelfcart.notification;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NotificationController {
    record Notification(String customerEmail, String subject, String body) { }

    private final JdbcClient jdbc;

    NotificationController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/notifications")
    List<Notification> all() {
        return jdbc.sql("""
                select customer_email, subject, body from notifications order by order_id
                """)
            .query(Notification.class)
            .list();
    }
}
