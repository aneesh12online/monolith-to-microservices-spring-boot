package com.shelfcart.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customers")
public class Customer {
    @Id private Long id;
    private String email;
    private String name;

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getName() { return name; }
}
