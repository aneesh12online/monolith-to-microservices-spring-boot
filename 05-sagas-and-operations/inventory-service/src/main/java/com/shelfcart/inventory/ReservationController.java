package com.shelfcart.inventory;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReservationController {
    record Request(Map<Long, Integer> items) { }

    private final Reservations reservations;

    ReservationController(Reservations reservations) {
        this.reservations = reservations;
    }

    @PutMapping("/api/reservations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reserve(@PathVariable UUID id, @RequestBody Request request) {
        reservations.reserve(id, request.items());
    }

    @DeleteMapping("/api/reservations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void release(@PathVariable UUID id) {
        reservations.release(id);
    }

    @GetMapping("/api/stock/{bookId}")
    Map<String, Object> stock(@PathVariable long bookId) {
        return Map.of("bookId", bookId, "quantity", reservations.quantity(bookId));
    }

    @ExceptionHandler(Reservations.OutOfStock.class)
    ProblemDetail outOfStock(Reservations.OutOfStock e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(Reservations.NotOwner.class)
    ProblemDetail notOwner(Reservations.NotOwner e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }
}
