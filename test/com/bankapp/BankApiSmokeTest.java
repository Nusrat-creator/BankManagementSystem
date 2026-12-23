package com.bankapp;

import com.bankapp.http.BankHttpServer;
import com.bankapp.model.Customer;
import com.bankapp.service.Bank;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;

/** Starts the real HTTP server on an ephemeral port and exercises key routes. */
public final class BankApiSmokeTest {

    private BankApiSmokeTest() { }

    public static void run() throws Exception {
        Bank bank = new Bank();
        bank.addCustomer(new Customer("Alex", "Example", "", "C-1", "", "", "", "", LocalDate.of(1998, 1, 1)));
        bank.openAccount("A-1", "C-1", "SAVINGS", new BigDecimal("100.00"), "AZN", "ACTIVE");

        BankHttpServer server = new BankHttpServer(bank, 0);
        server.start();
        try {
            HttpClient client = HttpClient.newHttpClient();
            String base = "http://127.0.0.1:" + server.getPort();

            HttpResponse<String> health = send(client, base + "/health", "GET", null);
            check(health.statusCode() == 200, "GET /health should return 200");

            HttpResponse<String> getAccount = send(client, base + "/accounts/A-1", "GET", null);
            check(getAccount.statusCode() == 200 && getAccount.body().contains("A-1"),
                    "GET /accounts/{id} should return account data");

            HttpResponse<String> deposit = send(client, base + "/accounts/A-1/deposit", "POST", "{\"amount\":25.00}");
            check(deposit.statusCode() == 200 && deposit.body().contains("125.00"),
                    "deposit endpoint should return updated balance");

            HttpResponse<String> createAccount = send(client, base + "/accounts", "POST",
                    "{\"accountNumber\":\"A-2\",\"customerId\":\"C-1\",\"accountType\":\"CURRENT\",\"balance\":25,\"currency\":\"AZN\"}");
            check(createAccount.statusCode() == 201 && createAccount.body().contains("A-2"),
                    "POST /accounts should create an account");

            HttpResponse<String> transfer = send(client, base + "/transfers", "POST",
                    "{\"sourceAccountNumber\":\"A-1\",\"destinationAccountNumber\":\"A-2\",\"amount\":10}");
            check(transfer.statusCode() == 200, "POST /transfers should succeed");

            HttpResponse<String> history = send(client, base + "/accounts/A-1/transactions", "GET", null);
            check(history.statusCode() == 200 && history.body().contains("TRANSFER_OUT"),
                    "account transaction history should include transfer record");

            HttpResponse<String> notFound = send(client, base + "/accounts/UNKNOWN", "GET", null);
            check(notFound.statusCode() == 404, "unknown account should return 404");

            HttpResponse<String> methodNotAllowed = send(client, base + "/accounts/A-1", "POST", "{}");
            check(methodNotAllowed.statusCode() == 405, "unsupported route method should return 405");

            HttpResponse<String> badJson = send(client, base + "/accounts/A-1/deposit", "POST", "{not-json}");
            check(badJson.statusCode() == 400, "invalid JSON should return 400");

            HttpResponse<String> createZeroBalance = send(client, base + "/accounts", "POST",
                    "{\"accountNumber\":\"A-3\",\"customerId\":\"C-1\",\"accountType\":\"SAVINGS\",\"balance\":0,\"currency\":\"AZN\"}");
            check(createZeroBalance.statusCode() == 201, "zero-balance account should be created");

            HttpResponse<String> block = send(client, base + "/accounts/A-3", "PUT", "{\"status\":\"BLOCKED\"}");
            check(block.statusCode() == 200 && block.body().contains("BLOCKED"), "PUT should block an account");

            HttpResponse<String> blockedDeposit = send(client, base + "/accounts/A-3/deposit", "POST", "{\"amount\":1}");
            check(blockedDeposit.statusCode() == 409, "blocked accounts should reject deposits");

            HttpResponse<String> unblock = send(client, base + "/accounts/A-3", "PUT", "{\"status\":\"ACTIVE\"}");
            check(unblock.statusCode() == 200, "PUT should reactivate a blocked account");

            HttpResponse<String> close = send(client, base + "/accounts/A-3", "DELETE", null);
            check(close.statusCode() == 204, "DELETE should close a zero-balance account");
        } finally {
            server.stop();
        }
    }

    private static HttpResponse<String> send(HttpClient client, String url, String method, String body)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url));
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
