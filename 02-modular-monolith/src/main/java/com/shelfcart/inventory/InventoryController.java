package com.shelfcart.inventory;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class InventoryController {
    private final Inventory inventory;

    InventoryController(Inventory inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/api/stock/{bookId}")
    Map<String, Object> stock(@PathVariable Long bookId) {
        return Map.of("bookId", bookId, "quantity", inventory.quantity(bookId));
    }
}
