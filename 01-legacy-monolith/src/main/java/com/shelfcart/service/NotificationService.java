package com.shelfcart.service;

import com.shelfcart.domain.NotificationLog;
import com.shelfcart.domain.Order;
import com.shelfcart.repository.NotificationLogRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationLogRepository log;

    public NotificationService(NotificationLogRepository log) {
        this.log = log;
    }

    public void orderConfirmed(Order order) {
        String body = "Hi " + order.getCustomer().getName() + ", we charged "
                + order.getTotal() + " for order " + order.getId() + ".";
        log.save(new NotificationLog(order.getCustomer().getEmail(),
                "Order " + order.getId() + " confirmed", body));
    }
}
