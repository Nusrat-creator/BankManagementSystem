package com.bankapp.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Transaction {
    //transactionId,accountNumber,transactionType,amount,timestamp,description
    private final String transactionId;
    private final String accountNumber;
    private final String transactionType;
    private final BigDecimal amount;
    private final LocalDateTime timestamp;
    private final String description;

    public Transaction(String transactionId, String accountNumber, String transactionType, BigDecimal amount, LocalDateTime timestamp, String description) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.transactionType = transactionType;
        this.amount = amount;
        this.timestamp = timestamp;
        this.description = description;

        if(transactionId == null || transactionId.isBlank()){
            throw new IllegalArgumentException("TransactionId is null or blank");
        }
        if(accountNumber == null || accountNumber.isBlank()){
            throw new IllegalArgumentException("AccountNumber is null or blank");
        }
        if(transactionType == null || transactionType.isBlank()){
            throw new IllegalArgumentException("TransactionType is null or blank");
        }
        if(amount == null || amount.compareTo(BigDecimal.ZERO) <= 0){
            throw new IllegalArgumentException("Amount is null or blank");
        }
        if(timestamp == null){
            throw new IllegalArgumentException("Timestamp is null or blank");
        }
        if(description == null){
            throw new IllegalArgumentException("Description is null or blank");
        }
    }
    public String getTransactionId() {
        return transactionId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getDescription() {
        return description;
    }
}
