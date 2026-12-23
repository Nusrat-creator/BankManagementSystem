package com.bankapp.service;

import com.bankapp.model.BankAccount;
import com.bankapp.model.Customer;
import com.bankapp.model.Transaction;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Contract for the banking operations exposed by the HTTP API. */
public interface BankService {

    void addCustomer(Customer customer);
    Optional<Customer> findCustomerById(String customerId);
    int getCustomerCount();

    BankAccount openAccount(
            String accountNumber,
            String customerId,
            String accountType,
            BigDecimal balance,
            String currency,
            String status
    );

    Optional<BankAccount> findAccountByNumber(String accountNumber);
    List<BankAccount> getAllAccounts();
    int getAccountCount();
    List<Transaction> getTransactionsByAccountNumber(String accountNumber);
    List<Transaction> getCustomerTransactions(String customerId);

    void depositToAccount(String accountNumber, BigDecimal amount);
    void withdrawFromAccount(String accountNumber, BigDecimal amount);
    void transfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amount);
    void changeAccountStatus(String accountNumber, String status);
    void closeAccount(String accountNumber);
}
