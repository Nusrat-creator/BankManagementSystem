package com.bankapp.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Immutable record of a balance-changing operation. */
public class Transaction {

    private final String transactionId;
    private final String accountNumber;
    private final String transactionType;
    private final BigDecimal amount;
    private final LocalDateTime timestamp;
    private final String description;

    public Transaction(
            String transactionId,
            String accountNumber,
            String transactionType,
            BigDecimal amount,
            LocalDateTime timestamp,
            String description
    ) {
        this.transactionId = requireText(transactionId, "Transaction ID");
        this.accountNumber = requireText(accountNumber, "Account number");
        this.transactionType = requireText(transactionType, "Transaction type");

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("Transaction timestamp cannot be null");
        }

        this.amount = amount;
        this.timestamp = timestamp;
        this.description = description == null ? "" : description.trim();
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty");
        }
        return value.trim();
    }

    public String getTransactionId() { return transactionId; }
    public String getAccountNumber() { return accountNumber; }
    public String getTransactionType() { return transactionType; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getDescription() { return description; }
}
