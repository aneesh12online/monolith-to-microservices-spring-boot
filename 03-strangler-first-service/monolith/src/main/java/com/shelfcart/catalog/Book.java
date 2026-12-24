package com.shelfcart.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "books")
class Book {
    @Id Long id;
    String isbn;
    String title;
    BigDecimal price;
}
