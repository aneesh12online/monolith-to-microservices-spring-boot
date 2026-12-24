package com.shelfcart.orders;

import com.shelfcart.catalog.Catalog;
import com.shelfcart.customers.Customers;
import com.shelfcart.inventory.Inventory;
import com.shelfcart.payments.Payments;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.transaction.support.TransactionTemplate;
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
    private final SagaLog sagas;
    private final TransactionTemplate transaction;

    Orders(Catalog catalog, Customers customers, Inventory inventory, Payments payments,
            OrderRepository orders, ApplicationEventPublisher events,
            SagaLog sagas, TransactionTemplate transaction) {
        this.catalog = catalog;
        this.customers = customers;
        this.inventory = inventory;
        this.payments = payments;
        this.orders = orders;
        this.events = events;
        this.sagas = sagas;
        this.transaction = transaction;
    }

    /**
     * An orchestrated saga. No database transaction is open while we call another
     * service: a slow neighbour must not hold our connections.
     */
    public Long place(Long customerId, Map<Long, Integer> items) {
        var customer = customers.customer(customerId);
        var order = new Order(customer.id(), customer.email());
        new TreeMap<>(items).forEach((bookId, quantity) -> {
            var book = catalog.book(bookId);
            order.addLine(bookId, book.title(), quantity, book.price());
        });

        UUID saga = UUID.randomUUID();
        sagas.started(saga);
        try {
            inventory.reserve(saga, items);
            payments.charge(customer.email(), order.total);
            return complete(saga, order, customer.name());
        } catch (RuntimeException failure) {
            compensate(saga, failure);
            throw failure;
        }
    }

    private Long complete(UUID saga, Order order, String customerName) {
        return transaction.execute(status -> {
            if (!sagas.finish(saga, "COMPLETED")) {
                throw new IllegalStateException("Order took too long and was cancelled");
            }
            orders.save(order);
            events.publishEvent(new OrderPlaced(order.id, order.customerEmail, customerName,
                    order.total, order.lines.stream()
                            .map(l -> new OrderPlaced.Line(
                                    l.bookId, l.title, l.quantity, l.unitPrice))
                            .toList()));
            return order.id;
        });
    }

    private void compensate(UUID saga, RuntimeException failure) {
        try {
            inventory.release(saga);
            sagas.finish(saga, "COMPENSATED");
        } catch (RuntimeException e) {
            // Left as STARTED: SagaRecovery will try again.
            failure.addSuppressed(e);
        }
    }

    @Transactional(readOnly = true)
    public OrderSummary find(Long id) {
        return orders.findById(id).map(OrderSummary::of)
                .orElseThrow(() -> new NoSuchElementException("No order " + id));
    }
}
