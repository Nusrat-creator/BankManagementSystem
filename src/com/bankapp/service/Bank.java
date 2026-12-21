package com.bankapp.service;

import com.bankapp.model.BankAccount;
import com.bankapp.model.Customer;
import java.util.*;
import com.bankapp.model.BankAccount;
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
}

