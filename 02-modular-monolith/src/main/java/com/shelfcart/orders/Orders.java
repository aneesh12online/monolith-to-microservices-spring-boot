package com.shelfcart.orders;

import com.shelfcart.catalog.Catalog;
import com.shelfcart.customers.Customers;
import com.shelfcart.inventory.Inventory;
import com.shelfcart.payments.Payments;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Orders {
    private final Catalog catalog;
    private final Customers customers;
    private final Inventory inventory;
    private final Payments payments;
    private final OrderRepository orders;
    private final ApplicationEventPublisher events;

    Orders(Catalog catalog, Customers customers, Inventory inventory, Payments payments,
            OrderRepository orders, ApplicationEventPublisher events) {
        this.catalog = catalog;
        this.customers = customers;
        this.inventory = inventory;
        this.payments = payments;
        this.orders = orders;
        this.events = events;
    }

    @Transactional
    public Long place(Long customerId, Map<Long, Integer> items) {
        var customer = customers.customer(customerId);
        var order = new Order(customer.id(), customer.email());
        new TreeMap<>(items).forEach((bookId, quantity) -> {
            var book = catalog.book(bookId);
            order.addLine(bookId, book.title(), quantity, book.price());
        });
        inventory.reserve(items);
        payments.charge(customer.email(), order.total);
        orders.save(order);
        events.publishEvent(new OrderPlaced(order.id, customer.email(), customer.name(),
                order.total, order.lines.stream()
                        .map(l -> new OrderPlaced.Line(l.bookId, l.title, l.quantity, l.unitPrice))
                        .toList()));
        return order.id;
    }

    @Transactional(readOnly = true)
    public OrderSummary find(Long id) {
        return orders.findById(id).map(OrderSummary::of)
                .orElseThrow(() -> new NoSuchElementException("No order " + id));
    }
}
