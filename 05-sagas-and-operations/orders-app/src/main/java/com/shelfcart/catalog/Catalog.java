package com.shelfcart.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/** The only thing other modules may use from the catalogue. */
@Service
public class Catalog {
    public record BookView(Long id, String isbn, String title, BigDecimal price) { }

    private final BookRepository books;

    Catalog(BookRepository books) {
        this.books = books;
    }

    public BookView book(Long id) {
        return books.findById(id).map(Catalog::view)
                .orElseThrow(() -> new NoSuchElementException("No book " + id));
    }

    public List<BookView> all() {
        return books.findAll(Sort.by("id")).stream().map(Catalog::view).toList();
    }

    private static BookView view(Book b) {
        return new BookView(b.id, b.isbn, b.title, b.price);
    }
}
