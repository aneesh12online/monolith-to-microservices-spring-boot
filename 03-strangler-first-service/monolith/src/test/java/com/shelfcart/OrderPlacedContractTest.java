package com.shelfcart;

import com.shelfcart.orders.OrderPlaced;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import tools.jackson.databind.json.JsonMapper;

/** Producer side: the monolith may add fields but may not drop or change one. */
class OrderPlacedContractTest {
    @Test
    void stillPublishesEverythingTheContractPromises() throws Exception {
        var event = new OrderPlaced(1001L, "ada@example.com", "Ada", new BigDecimal("107.90"),
                List.of(new OrderPlaced.Line(1L, "Refactoring in Small Steps", 2,
                                new BigDecimal("39.00")),
                        new OrderPlaced.Line(3L, "Queues All the Way Down", 1,
                                new BigDecimal("29.90"))));

        String published = JsonMapper.builder().build().writeValueAsString(event);

        JSONAssert.assertEquals(Files.readString(Path.of("../contracts/order-placed.json")),
                published, JSONCompareMode.LENIENT);
    }
}
