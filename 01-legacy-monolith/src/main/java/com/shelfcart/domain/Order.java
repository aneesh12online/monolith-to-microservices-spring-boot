package com.shelfcart.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {
    public enum Status { PAID }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Customer customer;
    @Enumerated(EnumType.STRING) private Status status;
    private BigDecimal total = BigDecimal.ZERO;
    private Instant createdAt;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() { }

    public Order(Customer customer) {
        this.customer = customer;
        this.createdAt = Instant.now();
        this.status = Status.PAID;
    }

    public void addLine(Book book, int quantity) {
        lines.add(new OrderLine(this, book, quantity));
        total = total.add(book.getPrice().multiply(BigDecimal.valueOf(quantity)));
    }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public Status getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderLine> getLines() { return lines; }
}
