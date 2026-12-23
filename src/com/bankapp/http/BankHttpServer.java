package com.bankapp.http;

import com.bankapp.service.BankService;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Owns the HTTP listener and worker-thread pool. */
public class BankHttpServer {

    private final BankService bank;
    private final int requestedPort;
    private HttpServer server;
    private ExecutorService executor;

    public BankHttpServer(BankService bank) {
        this(bank, configuredPort());
    }

    public BankHttpServer(BankService bank, int port) {
        if (bank == null) throw new IllegalArgumentException("Bank service cannot be null");
        if (port < 0 || port > 65535) throw new IllegalArgumentException("Port must be between 0 and 65535");
        this.bank = bank;
        this.requestedPort = port;
    }

    public synchronized void start() throws IOException {
        if (server != null) throw new IllegalStateException("HTTP server is already running");

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", requestedPort), 0);
        executor = Executors.newFixedThreadPool(8, runnable -> {
            Thread thread = new Thread(runnable, "bank-http-worker");
            thread.setDaemon(false);
            return thread;
        });
        server.setExecutor(executor);
        server.createContext("/", new BankApiHandler(bank));
        server.start();

        System.out.println("Bank HTTP server started at http://localhost:" + getPort());
    }

    public synchronized int getPort() {
        if (server == null) return requestedPort;
        return server.getAddress().getPort();
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(1);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private static int configuredPort() {
        String value = System.getenv("BANK_PORT");
        if (value == null || value.isBlank()) return 8080;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("BANK_PORT must be an integer", e);
        }
    }
}
