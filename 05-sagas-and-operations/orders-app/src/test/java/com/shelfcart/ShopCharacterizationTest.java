package com.shelfcart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Records what the system does today, so that we notice if it starts doing something else. */
@SpringBootTest(properties = "shelfcart.inventory.authenticate=false")
@AutoConfigureMockMvc
@Import(Containers.class)
class ShopCharacterizationTest {

    @DynamicPropertySource
    static void inventory(DynamicPropertyRegistry registry) {
        registry.add("shelfcart.inventory.url", FakeInventory::url);
    }

    @Autowired MockMvc mvc;
    @Autowired CircuitBreaker breaker;
    @Autowired JdbcClient jdbc;

    @BeforeEach
    void reset() {
        jdbc.sql("truncate notification_log, sales_facts, event_publication, order_lines, orders, order_sagas restart identity").update();
        FakeInventory.reset();
        breaker.reset(); // one test's failures must not open it for the next
    }

    @Test
    void catalogue() throws Exception {
        matchesGolden("catalogue", get("/api/books"));
    }

    @Test
    void placingAnOrder() throws Exception {
        matchesGolden("order-created", order("""
                {"customerId":1,"items":{"1":2,"3":1}}"""));
        assertThat(FakeInventory.calls).containsExactly("PUT");
        await().untilAsserted(() -> assertThat(count("notification_log")).isEqualTo(1));
    }

    @Test
    void declinedPaymentChangesNothing() throws Exception {
        matchesGolden("payment-declined", order("""
                {"customerId":2,"items":{"3":20}}"""));
        assertThat(FakeInventory.calls).containsExactly("PUT", "DELETE");
        assertThat(count("orders")).isZero();
        assertThat(count("notification_log")).isZero();
    }

    @Test
    void outOfStockChangesNothing() throws Exception {
        FakeInventory.mode = FakeInventory.Mode.OUT_OF_STOCK;
        matchesGolden("out-of-stock", order("""
                {"customerId":1,"items":{"1":1,"2":6}}"""));
        assertThat(count("orders")).isZero();
    }

    @Test
    void salesReport() throws Exception {
        mvc.perform(order("""
                {"customerId":1,"items":{"1":2}}""")).andReturn();
        mvc.perform(order("""
                {"customerId":2,"items":{"2":1}}""")).andReturn();
        await().until(() -> count("sales_facts") == 2);
        matchesGolden("sales-report", get("/api/reports/sales"));
    }

    @Test
    void aBrokenInventoryIsRetriedThenReportedAndCompensated() throws Exception {
        FakeInventory.mode = FakeInventory.Mode.BROKEN;

        var response = mvc.perform(order("""
                {"customerId":1,"items":{"1":1}}""")).andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(FakeInventory.calls).containsExactly("PUT", "PUT", "PUT", "DELETE");
        assertThat(count("orders")).isZero();
        assertThat(count("order_sagas where state = 'COMPENSATED'")).isEqualTo(1);
    }

    @Test
    void theTraceFollowsTheCall() throws Exception {
        mvc.perform(order("""
                {"customerId":1,"items":{"1":1}}""")).andReturn();

        assertThat(FakeInventory.traceparents).hasSize(1);
    }

    @Test
    void repeatedFailuresOpenTheBreakerAndCallsStop() throws Exception {
        FakeInventory.mode = FakeInventory.Mode.BROKEN;
        for (int i = 0; i < 4; i++) {
            mvc.perform(order("""
                    {"customerId":1,"items":{"1":1}}""")).andReturn();
        }

        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        FakeInventory.calls.clear();
        var response = mvc.perform(order("""
                {"customerId":1,"items":{"1":1}}""")).andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(FakeInventory.calls).doesNotContain("PUT");
    }

    private MockHttpServletRequestBuilder order(String json) {
        return post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(json);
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
