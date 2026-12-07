package com.example.monitor;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class App {

    private static final String SERVICE_NAME = "Infrastructure Health Monitor";

    public static String healthResponse() {
        return "{\"status\":\"UP\",\"service\":\"" + SERVICE_NAME + "\"}";
    }

    public static String statusResponse() {
        return "{\"service\":\"" + SERVICE_NAME
                + "\",\"status\":\"RUNNING\",\"version\":\"1.0.0\"}";
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getProperty("server.port", "8082"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);

        server.createContext("/health", exchange -> sendJson(exchange, healthResponse()));
        server.createContext("/api/status", exchange -> sendJson(exchange, statusResponse()));
        server.createContext("/", exchange -> sendJson(exchange,
                "{\"message\":\"Infrastructure Health Monitor is running\","
                        + "\"endpoints\":[\"/health\",\"/api/status\"]}"));

        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println(SERVICE_NAME + " started on port " + port);
    }

    private static void sendJson(HttpExchange exchange, String response) throws IOException {
        byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(200, responseBytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(responseBytes);
        }
    }
}
