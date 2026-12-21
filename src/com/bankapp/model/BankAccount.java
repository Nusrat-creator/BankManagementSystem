
package com.bankapp.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BankAccount {

    // accountNumber, customerId, accountType, balance, currency, status, createdAt

    private final String accountNumber;
    private final String customerId;
    private final String accountType;
    private BigDecimal balance;
    private final String currency;
    private String status;
    private final LocalDateTime createdAt;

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

        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Invalid account balance");
        }

        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Currency cannot be empty");
        }

        if (accountType == null || accountType.isBlank()) {
            throw new IllegalArgumentException("Account type cannot be empty");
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

    public void deposit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }

        balance = balance.add(amount);
    }




    public void withdraw(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }

        if (balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }

        balance = balance.subtract(amount);
    }













}
