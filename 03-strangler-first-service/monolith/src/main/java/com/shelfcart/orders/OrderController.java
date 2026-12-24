package com.shelfcart.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OrderController {
    record PlaceOrder(@NotNull Long customerId, @NotEmpty Map<Long, @Positive Integer> items) { }

    private final Orders orders;

    OrderController(Orders orders) {
        this.orders = orders;
    }

    @PostMapping("/api/orders")
    @ResponseStatus(HttpStatus.CREATED)
    OrderSummary place(@Valid @RequestBody PlaceOrder request) {
        return orders.find(orders.place(request.customerId(), request.items()));
    }

    @GetMapping("/api/orders/{id}")
    OrderSummary order(@PathVariable Long id) {
        return orders.find(id);
    }
}
