package com.shelfcart.service;

import com.shelfcart.domain.Book;
import com.shelfcart.domain.Customer;
import com.shelfcart.domain.Order;
import com.shelfcart.domain.Stock;
import com.shelfcart.repository.BookRepository;
import com.shelfcart.repository.CustomerRepository;
import com.shelfcart.repository.OrderRepository;
import com.shelfcart.repository.StockRepository;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The class everyone is afraid to change. */
@Service
public class OrderService {
    private final CustomerRepository customers;
    private final BookRepository books;
    private final StockRepository stock;
    private final OrderRepository orders;
    private final PaymentService payments;
    private final NotificationService notifications;

    public OrderService(CustomerRepository customers, BookRepository books,
            StockRepository stock, OrderRepository orders,
            PaymentService payments, NotificationService notifications) {
        this.customers = customers;
        this.books = books;
        this.stock = stock;
        this.orders = orders;
        this.payments = payments;
        this.notifications = notifications;
    }

    @Transactional
    public Order placeOrder(Long customerId, Map<Long, Integer> items) {
        Customer customer = customers.findById(customerId)
                .orElseThrow(() -> new NoSuchElementException("No customer " + customerId));
        Order order = new Order(customer);
        new TreeMap<>(items).forEach((bookId, quantity) -> {
            Book book = books.findById(bookId)
                    .orElseThrow(() -> new NoSuchElementException("No book " + bookId));
            Stock entry = stock.findById(bookId)
                    .orElseThrow(() -> new NoSuchElementException("No stock for " + bookId));
            entry.remove(quantity);
            order.addLine(book, quantity);
        });
        payments.charge(customer.getEmail(), order.getTotal());
        orders.save(order);
        notifications.orderConfirmed(order);
        return order;
    }

    @Transactional(readOnly = true)
    public OrderSummary find(Long id) {
        Order o = orders.findById(id)
                .orElseThrow(() -> new NoSuchElementException("No order " + id));
        return OrderSummary.of(o);
    }
}
