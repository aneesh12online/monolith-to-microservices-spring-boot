package com.shelfcart.inventory;

import java.util.Map;
import java.util.UUID;

/** Orders still talks to "inventory". What is behind it has changed completely. */
public interface Inventory {
    void reserve(UUID reservationId, Map<Long, Integer> items);

    void release(UUID reservationId);
}
