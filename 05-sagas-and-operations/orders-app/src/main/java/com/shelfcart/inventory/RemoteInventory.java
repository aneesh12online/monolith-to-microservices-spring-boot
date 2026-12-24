package com.shelfcart.inventory;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Component
class RemoteInventory implements Inventory {
    private final RestClient rest;
    private final CircuitBreaker breaker;

    RemoteInventory(RestClient inventoryClient, CircuitBreaker inventoryBreaker) {
        this.rest = inventoryClient;
        this.breaker = inventoryBreaker;
    }

    // Retrying is safe only because the service treats the id as an idempotency key.
    @Override
    @Retryable(includes = {ResourceAccessException.class, HttpServerErrorException.class},
            maxRetries = 2, delay = 100, multiplier = 2)
    public void reserve(UUID reservationId, Map<Long, Integer> items) {
        try {
            breaker.executeRunnable(() -> rest.put()
                    .uri("/api/reservations/{id}", reservationId)
                    .body(Map.of("items", items))
                    .retrieve()
                    .toBodilessEntity());
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                ProblemDetail problem = e.getResponseBodyAs(ProblemDetail.class);
                throw new OutOfStockException(problem == null ? "Out of stock"
                        : problem.getDetail());
            }
            throw e;
        }
    }

    @Override
    @Retryable(includes = {ResourceAccessException.class, HttpServerErrorException.class},
            maxRetries = 2, delay = 100, multiplier = 2)
    public void release(UUID reservationId) {
        rest.delete().uri("/api/reservations/{id}", reservationId)
                .retrieve().toBodilessEntity();
    }
}
