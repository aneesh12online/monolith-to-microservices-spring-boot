package com.shelfcart;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** A stand-in for the inventory service that can be told to misbehave. */
final class FakeInventory {
    enum Mode { OK, OUT_OF_STOCK, BROKEN }

    static final List<String> calls = new CopyOnWriteArrayList<>();
    static final List<String> traceparents = new CopyOnWriteArrayList<>();
    static volatile Mode mode = Mode.OK;
    static final HttpServer server = start();

    static String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    static void reset() {
        calls.clear();
        traceparents.clear();
        mode = Mode.OK;
    }

    private static HttpServer start() {
        try {
            HttpServer http = HttpServer.create(new InetSocketAddress(0), 0);
            http.createContext("/", FakeInventory::handle);
            http.start();
            return http;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void handle(HttpExchange exchange) throws IOException {
        calls.add(exchange.getRequestMethod());
        String trace = exchange.getRequestHeaders().getFirst("traceparent");
        if (trace != null) {
            traceparents.add(trace);
        }
        exchange.getRequestBody().readAllBytes();
        boolean reserve = exchange.getRequestMethod().equals("PUT");
        if (reserve && mode == Mode.OUT_OF_STOCK) {
            byte[] body = """
                    {"status":409,"detail":"Not enough stock for book 2"}""".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/problem+json");
            exchange.sendResponseHeaders(409, body.length);
            exchange.getResponseBody().write(body);
        } else {
            exchange.sendResponseHeaders(reserve && mode == Mode.BROKEN ? 500 : 204, -1);
        }
        exchange.close();
    }
}
