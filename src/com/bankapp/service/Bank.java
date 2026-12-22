
package com.bankapp.service;

import com.bankapp.model.*;

import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Bank {

    private final Map<String, Customer> customers = new HashMap<>();
    private final Map<String, BankAccount> accounts = new HashMap<>();

    // CUSTOMER MANAGEMENT

    public void addCustomer(Customer customer) {
        if (customers.containsKey(customer.getCustomerId())) {
            throw new IllegalArgumentException("Customer ID already exists!");
        }

        customers.put(customer.getCustomerId(), customer);
    }

    public Optional<Customer> findCustomerById(String customerId) {
        return Optional.ofNullable(customers.get(customerId));
    }

    public int getCustomerCount() {
        return customers.size();
    }

    // BANK ACCOUNT MANAGEMENT

    public BankAccount openAccount(
            String accountNumber,
            String customerId,
            String accountType,
            BigDecimal balance,
            String currency,
            String status) {

        if (!customers.containsKey(customerId)) {
            throw new IllegalArgumentException("Customer does not exist!");
        }

        if (accounts.containsKey(accountNumber)) {
            throw new IllegalArgumentException("Account number already exists!");
        }

        BankAccount account = new BankAccount(
                accountNumber,
                customerId,
                accountType,
                balance,
                currency,
                status,
                LocalDateTime.now()
        );

        accounts.put(accountNumber, account);

        return account;
    }

    public Optional<BankAccount> findAccountByNumber(String accountNumber) {
        return Optional.ofNullable(accounts.get(accountNumber));
    }

    public int getAccountCount() {
        return accounts.size();
    }

    // TRANSACTION HISTORY BY ACCOUNT

    public List<Transaction> getTransactionsByAccountNumber(String accountNumber) {

        BankAccount account = accounts.get(accountNumber);

        if (account == null) {
            throw new IllegalArgumentException(
                    "Account not found: " + accountNumber
            );
        }

        return account.getTransactions();
    }

    // TRANSACTION HISTORY BY CUSTOMER

    public List<Transaction> getCustomerTransactions(String customerId) {

        if (!customers.containsKey(customerId)) {
            throw new IllegalArgumentException("Customer does not exist!");
        }

        List<Transaction> customerTransactions = new ArrayList<>();

        for (BankAccount account : accounts.values()) {

            if (account.getCustomerId().equals(customerId)) {

                customerTransactions.addAll(account.getTransactions());

            }
        }

        return Collections.unmodifiableList(customerTransactions);
    }


    public void transfer(
            String sourceAccountNumber,
            String destinationAccountNumber,
            BigDecimal amount
    ) {

        // 1. Find source account
        BankAccount sourceAccount = accounts.get(sourceAccountNumber);

        // 2. Find destination account
        BankAccount destinationAccount = accounts.get(destinationAccountNumber);

        // 3. Validate accounts
        if (sourceAccount == null || destinationAccount == null) {
            throw new IllegalArgumentException("Account not found!");
        }

        // 4. Prevent transferring to the same account
        if (sourceAccountNumber.equals(destinationAccountNumber)) {
            throw new IllegalArgumentException(
                    "Cannot transfer money to the same account!"
            );
        }

        // 5. Validate amount
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive!");
        }

        // 6. Check currency
        if (!sourceAccount.getCurrency().equals(destinationAccount.getCurrency())) {
            throw new IllegalArgumentException("Currency mismatch!");
        }

        // 7. Check sufficient balance
        if (sourceAccount.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds!");
        }

        // 8. Execute transfer
        sourceAccount.withdraw(
                amount,
                "TRANSFER_OUT",
                "Transfer to " + destinationAccountNumber
        );

        destinationAccount.deposit(
                amount,
                "TRANSFER_IN",
                "Transfer from " + sourceAccountNumber
        );
    }




}
