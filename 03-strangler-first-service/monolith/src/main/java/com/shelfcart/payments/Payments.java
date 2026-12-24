package com.shelfcart.payments;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;

/** Stands in for a payment provider: any charge above the limit is declined. */
@Service
public class Payments {
    private static final BigDecimal LIMIT = new BigDecimal("500.00");

    public void charge(String customerEmail, BigDecimal amount) {
        if (amount.compareTo(LIMIT) > 0) {
            throw new PaymentDeclinedException("Payment declined for " + amount);
        }
    }
}
