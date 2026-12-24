package com.shelfcart.inventory;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ReservationSecurityTest {
    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired MockMvc mvc;

    private final String path = "/api/reservations/" + UUID.randomUUID();

    @Test
    void anonymousCallsAreRejected() throws Exception {
        mvc.perform(delete(path)).andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenWithoutTheScopeIsForbidden() throws Exception {
        mvc.perform(delete(path).with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void theScopeOpensTheDoor() throws Exception {
        mvc.perform(delete(path).with(jwt().authorities(
                        new SimpleGrantedAuthority("SCOPE_inventory.write"))))
                .andExpect(status().isNoContent());
    }
}
