package com.bankapp.model;

import com.bankapp.exception.InsufficientFundsException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** A bank account. All mutable state is protected by synchronized methods. */
public class BankAccount {

    private final String accountNumber;
    private final String customerId;
    private final String accountType;
    private BigDecimal balance;
    private final String currency;
    private String status;
    private final LocalDateTime createdAt;
    private final List<Transaction> transactions = new ArrayList<>();

    public BankAccount(
            String accountNumber,
            String customerId,
            String accountType,
            BigDecimal balance,
            String currency,
            String status,
            LocalDateTime createdAt
    ) {
        this.accountNumber = requireText(accountNumber, "Account number");
        this.customerId = requireText(customerId, "Customer ID");
        this.accountType = requireText(accountType, "Account type").toUpperCase();
        if (!List.of("SAVINGS", "CURRENT").contains(this.accountType)) {
            throw new IllegalArgumentException("Account type must be SAVINGS or CURRENT");
        }
        this.currency = requireText(currency, "Currency").toUpperCase();
        if (!this.currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be a three-letter code such as AZN or USD");
        }
        this.status = normalizeStatus(status);

        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Account balance cannot be negative or null");
        }
        if (createdAt == null) {
            throw new IllegalArgumentException("Creation date cannot be null");
        }

        this.balance = balance;
        this.createdAt = createdAt;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty");
        }
        return value.trim();
    }

    private static String normalizeStatus(String value) {
        String normalized = requireText(value, "Account status").toUpperCase();
        if (!List.of("ACTIVE", "BLOCKED", "CLOSED").contains(normalized)) {
            throw new IllegalArgumentException("Status must be ACTIVE, BLOCKED, or CLOSED");
        }
        return normalized;
    }

    public String getAccountNumber() { return accountNumber; }
    public String getCustomerId() { return customerId; }
    public String getAccountType() { return accountType; }
    public synchronized BigDecimal getBalance() { return balance; }
    public String getCurrency() { return currency; }
    public synchronized String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    /** Default deposit operation records a DEPOSIT transaction. */
    public synchronized void deposit(BigDecimal amount) {
        deposit(amount, "DEPOSIT", "Money deposited");
    }

    /** Adds funds and its transaction record as one synchronized operation. */
    public synchronized void deposit(
            BigDecimal amount,
            String transactionType,
            String description
    ) {
        validateTransaction(amount, transactionType);
        ensureActive();

        Transaction transaction = createTransaction(transactionType, amount, description);
        transactions.add(transaction);
        balance = balance.add(amount);
    }

    /** Default withdrawal operation records a WITHDRAWAL transaction. */
    public synchronized void withdraw(BigDecimal amount) {
        withdraw(amount, "WITHDRAWAL", "Money withdrawn");
    }

    /** Removes funds and its transaction record as one synchronized operation. */
    public synchronized void withdraw(
            BigDecimal amount,
            String transactionType,
            String description
    ) {
        validateTransaction(amount, transactionType);
        ensureActive();

        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        Transaction transaction = createTransaction(transactionType, amount, description);
        transactions.add(transaction);
        balance = balance.subtract(amount);
    }

    private Transaction createTransaction(
            String transactionType,
            BigDecimal amount,
            String description
    ) {
        return new Transaction(
                UUID.randomUUID().toString(),
                accountNumber,
                transactionType,
                amount,
                LocalDateTime.now(),
                description
        );
    }

    private void validateTransaction(BigDecimal amount, String transactionType) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }
        requireText(transactionType, "Transaction type");
    }

    private void ensureActive() {
        if (!"ACTIVE".equals(status)) {
            throw new IllegalStateException("Account is not active");
        }
    }

    /** Changes between ACTIVE and BLOCKED. Closing is handled separately. */
    public synchronized void changeStatus(String newStatus) {
        String normalized = normalizeStatus(newStatus);
        if ("CLOSED".equals(status)) {
            throw new IllegalStateException("A closed account cannot be reactivated");
        }
        if ("CLOSED".equals(normalized)) {
            throw new IllegalArgumentException("Use close() to close an account");
        }
        status = normalized;
    }

    public synchronized void close() {
        if (balance.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException("Account must have a zero balance before closing");
        }
        status = "CLOSED";
    }

    /** Returns an immutable snapshot, not a live view of the internal list. */
    public synchronized List<Transaction> getTransactions() {
        return Collections.unmodifiableList(new ArrayList<>(transactions));
    }

    public synchronized int getTransactionCount() {
        return transactions.size();
    }
}
