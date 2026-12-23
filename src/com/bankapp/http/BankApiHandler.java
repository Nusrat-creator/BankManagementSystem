package com.bankapp.http;

import com.bankapp.exception.AccountNotFoundException;
import com.bankapp.exception.CustomerNotFoundException;
import com.bankapp.exception.InsufficientFundsException;
import com.bankapp.exception.ResourceConflictException;
import com.bankapp.model.BankAccount;
import com.bankapp.model.Customer;
import com.bankapp.service.BankService;
import com.bankapp.util.Json;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Routes HTTP requests to the banking service and maps errors to HTTP status codes. */
public class BankApiHandler implements HttpHandler {

    private static final int MAX_BODY_BYTES = 1_048_576;
    private final BankService bank;

    public BankApiHandler(BankService bank) {
        this.bank = bank;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod().toUpperCase();
            String path = exchange.getRequestURI().getPath();
            String[] parts = Arrays.stream(path.split("/"))
                    .filter(part -> !part.isBlank())
                    .toArray(String[]::new);

            if (method.equals("OPTIONS")) {
                exchange.getResponseHeaders().set("Allow", "GET, POST, PUT, DELETE, OPTIONS");
                sendNoContent(exchange);
                return;
            }

            if (parts.length == 1 && parts[0].equals("health")) {
                requireMethod(method, "GET");
                sendJson(exchange, 200, Map.of("status", "UP", "service", "banking-management-system"));
                return;
            }

            if (parts.length > 0 && parts[0].equals("accounts")) {
                handleAccounts(exchange, method, parts);
                return;
            }

            if (parts.length > 0 && parts[0].equals("customers")) {
                handleCustomers(exchange, method, parts);
                return;
            }

            if (parts.length == 1 && parts[0].equals("transfers")) {
                requireMethod(method, "POST");
                Map<String, Object> request = readJsonObject(exchange);
                bank.transfer(
                        requiredString(request, "sourceAccountNumber"),
                        requiredString(request, "destinationAccountNumber"),
                        requiredAmount(request, "amount")
                );
                sendJson(exchange, 200, Map.of("message", "Transfer completed"));
                return;
            }

            sendError(exchange, 404, "Endpoint not found");
        } catch (MethodNotAllowedException e) {
            exchange.getResponseHeaders().set("Allow", e.allowed);
            sendError(exchange, 405, "HTTP method not allowed");
        } catch (AccountNotFoundException | CustomerNotFoundException e) {
            sendError(exchange, 404, e.getMessage());
        } catch (InsufficientFundsException | ResourceConflictException e) {
            sendError(exchange, 409, e.getMessage());
        } catch (IllegalArgumentException e) {
            sendError(exchange, 400, e.getMessage());
        } catch (IllegalStateException e) {
            sendError(exchange, 409, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            sendError(exchange, 500, "Internal server error");
        } finally {
            exchange.close();
        }
    }

    private void handleAccounts(HttpExchange exchange, String method, String[] parts) throws IOException {
        if (parts.length == 1) {
            if (method.equals("GET")) {
                sendJson(exchange, 200, ApiJson.accounts(bank.getAllAccounts()));
                return;
            }
            if (method.equals("POST")) {
                Map<String, Object> request = readJsonObject(exchange);
                BankAccount account = bank.openAccount(
                        requiredString(request, "accountNumber"),
                        requiredString(request, "customerId"),
                        requiredString(request, "accountType"),
                        requiredAmount(request, "balance"),
                        requiredString(request, "currency"),
                        optionalString(request, "status", "ACTIVE")
                );
                exchange.getResponseHeaders().set("Location", "/accounts/" + account.getAccountNumber());
                sendJson(exchange, 201, ApiJson.account(account));
                return;
            }
            methodNotAllowed(exchange, "GET, POST");
            return;
        }

        String accountNumber = parts[1];
        if (parts.length == 2) {
            if (method.equals("GET")) {
                BankAccount account = bank.findAccountByNumber(accountNumber)
                        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));
                sendJson(exchange, 200, ApiJson.account(account));
                return;
            }
            if (method.equals("PUT")) {
                Map<String, Object> request = readJsonObject(exchange);
                bank.changeAccountStatus(accountNumber, requiredString(request, "status"));
                BankAccount account = bank.findAccountByNumber(accountNumber).orElseThrow();
                sendJson(exchange, 200, ApiJson.account(account));
                return;
            }
            if (method.equals("DELETE")) {
                bank.closeAccount(accountNumber);
                sendNoContent(exchange);
                return;
            }
            methodNotAllowed(exchange, "GET, PUT, DELETE");
            return;
        }

        if (parts.length == 3 && parts[2].equals("transactions")) {
            requireMethod(method, "GET");
            sendJson(exchange, 200, ApiJson.transactions(bank.getTransactionsByAccountNumber(accountNumber)));
            return;
        }

        if (parts.length == 3 && parts[2].equals("deposit")) {
            requireMethod(method, "POST");
            Map<String, Object> request = readJsonObject(exchange);
            bank.depositToAccount(accountNumber, requiredAmount(request, "amount"));
            BankAccount account = bank.findAccountByNumber(accountNumber).orElseThrow();
            sendJson(exchange, 200, ApiJson.account(account));
            return;
        }

        if (parts.length == 3 && parts[2].equals("withdraw")) {
            requireMethod(method, "POST");
            Map<String, Object> request = readJsonObject(exchange);
            bank.withdrawFromAccount(accountNumber, requiredAmount(request, "amount"));
            BankAccount account = bank.findAccountByNumber(accountNumber).orElseThrow();
            sendJson(exchange, 200, ApiJson.account(account));
            return;
        }

        sendError(exchange, 404, "Account endpoint not found");
    }

    private void handleCustomers(HttpExchange exchange, String method, String[] parts) throws IOException {
        requireMethod(method, "GET");
        if (parts.length == 2) {
            Customer customer = bank.findCustomerById(parts[1])
                    .orElseThrow(() -> new CustomerNotFoundException("Customer not found: " + parts[1]));
            sendJson(exchange, 200, ApiJson.customer(customer));
            return;
        }
        if (parts.length == 3 && parts[2].equals("transactions")) {
            sendJson(exchange, 200, ApiJson.transactions(bank.getCustomerTransactions(parts[1])));
            return;
        }
        sendError(exchange, 404, "Customer endpoint not found");
    }

    private Map<String, Object> readJsonObject(HttpExchange exchange) throws IOException {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new IllegalArgumentException("Request body exceeds 1 MB");
        }
        if (body.length == 0) throw new IllegalArgumentException("JSON request body is required");
        return Json.parseObject(new String(body, StandardCharsets.UTF_8));
    }

    private static String requiredString(Map<String, Object> request, String key) {
        Object value = request.get(key);
        if (!(value instanceof String string) || string.isBlank()) {
            throw new IllegalArgumentException("Field '" + key + "' is required and must be a string");
        }
        return string.trim();
    }

    private static String optionalString(Map<String, Object> request, String key, String fallback) {
        Object value = request.get(key);
        if (value == null) return fallback;
        if (!(value instanceof String string) || string.isBlank()) {
            throw new IllegalArgumentException("Field '" + key + "' must be a non-empty string");
        }
        return string.trim();
    }

    private static BigDecimal requiredAmount(Map<String, Object> request, String key) {
        Object value = request.get(key);
        if (value instanceof BigDecimal amount) return amount;
        if (value instanceof Number number) return new BigDecimal(number.toString());
        throw new IllegalArgumentException("Field '" + key + "' is required and must be a number");
    }

    private static void requireMethod(String actual, String allowed) {
        if (!actual.equals(allowed)) {
            throw new MethodNotAllowedException(allowed);
        }
    }

    private void methodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        sendError(exchange, 405, "HTTP method not allowed");
    }

    private void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = Json.stringify(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private void sendError(HttpExchange exchange, int status, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", message == null || message.isBlank() ? "Request failed" : message);
        sendJson(exchange, status, body);
    }

    private void sendNoContent(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(204, -1);
    }

    private static final class MethodNotAllowedException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final String allowed;
        private MethodNotAllowedException(String allowed) { this.allowed = allowed; }
    }
}
