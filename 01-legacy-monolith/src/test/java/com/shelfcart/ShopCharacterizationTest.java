package com.shelfcart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Records what the system does today, so that we notice if it starts doing something else. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ShopCharacterizationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;

    @BeforeEach
    void reset() {
        jdbc.sql("truncate notification_log, order_lines, orders restart identity").update();
        jdbc.sql("update stock set quantity = case book_id when 1 then 20 when 2 then 5 else 100 end")
                .update();
    }

    @Test
    void catalogue() throws Exception {
        matchesGolden("catalogue", get("/api/books"));
    }

    @Test
    void placingAnOrder() throws Exception {
        matchesGolden("order-created", order("""
                {"customerId":1,"items":{"1":2,"3":1}}"""));
        assertThat(quantity(1)).isEqualTo(18);
        assertThat(count("notification_log")).isEqualTo(1);
    }

    @Test
    void declinedPaymentChangesNothing() throws Exception {
        matchesGolden("payment-declined", order("""
                {"customerId":2,"items":{"3":20}}"""));
        assertThat(quantity(3)).isEqualTo(100);
        assertThat(count("orders")).isZero();
        assertThat(count("notification_log")).isZero();
    }

    @Test
    void outOfStockChangesNothing() throws Exception {
        matchesGolden("out-of-stock", order("""
                {"customerId":1,"items":{"1":1,"2":6}}"""));
        assertThat(quantity(1)).isEqualTo(20);
    }

    @Test
    void salesReport() throws Exception {
        mvc.perform(order("""
                {"customerId":1,"items":{"1":2}}""")).andReturn();
        mvc.perform(order("""
                {"customerId":2,"items":{"2":1}}""")).andReturn();
        matchesGolden("sales-report", get("/api/reports/sales"));
    }

    private MockHttpServletRequestBuilder order(String json) {
        return post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private int quantity(long bookId) {
        return jdbc.sql("select quantity from stock where book_id = ?")
                .param(bookId).query(Integer.class).single();
    }

    private int count(String table) {
        return jdbc.sql("select count(*) from " + table).query(Integer.class).single();
    }

    /**
     * First run writes the file. Later runs compare against it. JSON is compared by
     * meaning, so a different field order passes and a different value does not.
     */
    private void matchesGolden(String name, MockHttpServletRequestBuilder request) throws Exception {
        MvcResult result = mvc.perform(request).andReturn();
        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        Path file = Path.of("src/test/resources/golden", name + ".txt");
        if (Files.notExists(file)) {
            Files.writeString(file, status + "\n" + body + "\n");
        }
        String[] golden = Files.readString(file).split("\n", 2);
        assertThat(status).isEqualTo(Integer.parseInt(golden[0]));
        JSONAssert.assertEquals(golden[1], body, JSONCompareMode.STRICT);
    }
}
