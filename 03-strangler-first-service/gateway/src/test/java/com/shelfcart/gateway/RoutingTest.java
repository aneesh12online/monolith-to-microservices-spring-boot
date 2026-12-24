package com.shelfcart.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RoutingTest {
    static final HttpServer monolith = backend("monolith");
    static final HttpServer service = backend("notification-service");

    @LocalServerPort int port;

    @DynamicPropertySource
    static void backends(DynamicPropertyRegistry registry) {
        registry.add("shelfcart.monolith-url", () -> url(monolith));
        registry.add("shelfcart.notification-url", () -> url(service));
    }

    @AfterAll
    static void stop() {
        monolith.stop(0);
        service.stop(0);
    }

    @Test
    void trafficStaysOnTheMonolithUntilTheSwitchIsThrown() throws Exception {
        assertThat(get("/api/notifications", false)).isEqualTo("monolith");
        assertThat(get("/api/books", false)).isEqualTo("monolith");
    }

    @Test
    void previewHeaderReachesTheNewService() throws Exception {
        assertThat(get("/api/notifications", true)).isEqualTo("notification-service");
    }

    private String get(String path, boolean preview) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (preview) {
            request.header("X-Preview", "true");
        }
        return HttpClient.newHttpClient()
                .send(request.build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String url(HttpServer server) {
        return "http://localhost:" + server.getAddress().getPort();
    }

    private static HttpServer backend(String name) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
            server.createContext("/", exchange -> {
                byte[] body = name.getBytes();
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
