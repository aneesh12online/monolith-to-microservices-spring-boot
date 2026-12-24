package com.shelfcart.web;

import com.shelfcart.domain.Book;
import com.shelfcart.repository.BookRepository;
import com.shelfcart.repository.SalesReportRepository;
import com.shelfcart.repository.SalesReportRepository.SalesRow;
import com.shelfcart.repository.StockRepository;
import com.shelfcart.service.OrderService;
import com.shelfcart.service.OrderSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ShopController {
    public record PlaceOrder(@NotNull Long customerId,
            @NotEmpty Map<Long, @Positive Integer> items) { }

    private final BookRepository books;
    private final StockRepository stock;
    private final OrderService orders;
    private final SalesReportRepository reports;

    public ShopController(BookRepository books, StockRepository stock,
            OrderService orders, SalesReportRepository reports) {
        this.books = books;
        this.stock = stock;
        this.orders = orders;
        this.reports = reports;
    }

    @GetMapping("/books")
    public List<Book> books() {
        return books.findAll(Sort.by("id"));
    }

    @GetMapping("/stock/{bookId}")
    public Map<String, Object> stock(@PathVariable Long bookId) {
        return Map.of("bookId", bookId,
                "quantity", stock.findById(bookId).orElseThrow().getQuantity());
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderSummary place(@Valid @RequestBody PlaceOrder request) {
        return orders.find(orders.placeOrder(request.customerId(), request.items()).getId());
    }

    @GetMapping("/orders/{id}")
    public OrderSummary order(@PathVariable Long id) {
        return orders.find(id);
    }

    @GetMapping("/reports/sales")
    public List<SalesRow> sales() {
        return reports.salesByTitleAndCustomer();
    }
}
