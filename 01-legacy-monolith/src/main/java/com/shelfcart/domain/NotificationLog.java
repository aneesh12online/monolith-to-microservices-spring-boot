package com.shelfcart.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "notification_log")
public class NotificationLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String customerEmail;
    private String subject;
    private String body;
    private Instant sentAt;

    protected NotificationLog() { }

    public NotificationLog(String customerEmail, String subject, String body) {
        this.customerEmail = customerEmail;
        this.subject = subject;
        this.body = body;
        this.sentAt = Instant.now();
    }

    public String getCustomerEmail() { return customerEmail; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
}
