package com.shelfcart.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shelfcart.Containers;
import com.shelfcart.catalog.Catalog;
import com.shelfcart.customers.Customers;
import com.shelfcart.inventory.Inventory;
import com.shelfcart.payments.Payments;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Boots the orders module alone. Its neighbours are mocks. */
@ApplicationModuleTest
@Import(Containers.class)
class OrdersModuleTest {
    @MockitoBean Catalog catalog;
    @MockitoBean Customers customers;
    @MockitoBean Inventory inventory;
    @MockitoBean Payments payments;

    @Autowired Orders orders;

    @Test
    void announcesEveryPlacedOrder(Scenario scenario) {
        when(customers.customer(1L))
                .thenReturn(new Customers.Customer(1L, "ada@example.com", "Ada"));
        when(catalog.book(1L)).thenReturn(
                new Catalog.BookView(1L, "x", "Small Steps", new BigDecimal("39.00")));

        scenario.stimulate(() -> orders.place(1L, Map.of(1L, 2)))
                .andWaitForEventOfType(OrderPlaced.class)
                .toArriveAndVerify(event ->
                        assertThat(event.total()).isEqualByComparingTo("78.00"));
    }
}
