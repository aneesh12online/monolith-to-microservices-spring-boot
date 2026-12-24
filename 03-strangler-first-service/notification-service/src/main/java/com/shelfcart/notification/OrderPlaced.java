package com.shelfcart.notification;

import java.math.BigDecimal;

/** The service's own view of the event: only the fields it needs. */
record OrderPlaced(Long orderId, String customerEmail, String customerName, BigDecimal total) { }
