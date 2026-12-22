
package com.bankapp.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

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
            LocalDateTime createdAt) {

        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Account number cannot be empty");
        }

        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID cannot be empty");
        }

        if (accountType == null || accountType.isBlank()) {
            throw new IllegalArgumentException("Account type cannot be empty");
        }

        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Invalid account balance");
        }

        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Currency cannot be empty");
        }

        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Account status cannot be empty");
        }

        if (createdAt == null) {
            throw new IllegalArgumentException("Creation date cannot be null");
        }

        this.accountNumber = accountNumber;
        this.customerId = customerId;
        this.accountType = accountType;
        this.balance = balance;
        this.currency = currency;
        this.status = status;
        this.createdAt = createdAt;
    }

    // GETTERS

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getAccountType() {
        return accountType;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getCurrency() {
        return currency;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // DEPOSIT

    public void deposit(BigDecimal amount) {
        deposit(amount, "DEPOSIT", "Money deposited");
    }

    public void deposit(
            BigDecimal amount,
            String transactionType,
            String description) {

        validateTransaction(amount, transactionType);

        Transaction transaction = new Transaction(
                UUID.randomUUID().toString(),
                accountNumber,
                transactionType,
                amount,
                LocalDateTime.now(),
                description
        );

        transactions.add(transaction);
        balance = balance.add(amount);
    }

    // WITHDRAW

    public void withdraw(BigDecimal amount) {
        withdraw(amount, "WITHDRAWAL", "Money withdrawn");
    }

    public void withdraw(
            BigDecimal amount,
            String transactionType,
            String description) {

        validateTransaction(amount, transactionType);

        if (balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }

        Transaction transaction = new Transaction(
                UUID.randomUUID().toString(),
                accountNumber,
                transactionType,
                amount,
                LocalDateTime.now(),
                description
        );

        transactions.add(transaction);
        balance = balance.subtract(amount);
    }

    // VALIDATION

    private void validateTransaction(
            BigDecimal amount,
            String transactionType) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }

        if (transactionType == null || transactionType.isBlank()) {
            throw new IllegalArgumentException("Transaction type cannot be empty");
        }
    }

    // TRANSACTION HISTORY

    public void addTransaction(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction cannot be null");
        }

        transactions.add(transaction);
    }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    public int getTransactionCount() {
        return transactions.size();
    }
}
