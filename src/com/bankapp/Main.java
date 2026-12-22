
package com.bankapp;

import com.bankapp.model.Customer;
import com.bankapp.model.BankAccount;
import com.bankapp.model.Transaction;
import com.bankapp.repository.CustomerRepository;
import com.bankapp.service.Bank;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

public class Main {

    public static void main(String[] args) {

        try {
            CustomerRepository repository = new CustomerRepository();

            List<Customer> customers = repository.loadCustomers();

            System.out.println("Total customers: " + customers.size());

            customers.stream()
                    .limit(5)
                    .forEach(customer ->
                            System.out.println(
                                    customer.getName() + " -> " +
                                            customer.getCustomerId()
                            )
                    );

            Bank bank = new Bank();

            // Add all customers to Bank
            customers.forEach(bank::addCustomer);

            // Find first customer
            Customer customer = customers.get(0);

            Optional<Customer> result =
                    bank.findCustomerById(customer.getCustomerId());

            System.out.println("Bank customers: " + bank.getCustomerCount());

            result.ifPresent(c ->
                    System.out.println("Found customer: " + c.getName())
            );

            // Open first account
            BankAccount account1 = bank.openAccount(
                    "ACC10001",
                    customer.getCustomerId(),
                    "SAVINGS",
                    new BigDecimal("0.00"),
                    "AZN",
                    "ACTIVE"
            );

            // Open second account for the SAME customer
            BankAccount account2 = bank.openAccount(
                    "ACC10002",
                    customer.getCustomerId(),
                    "CURRENT",
                    new BigDecimal("0.00"),
                    "AZN",
                    "ACTIVE"
            );

            // Account 1 transactions
            account1.deposit(new BigDecimal("200.00"));
            account1.withdraw(new BigDecimal("50.00"));

            // Account 2 transactions
            account2.deposit(new BigDecimal("500.00"));
            account2.withdraw(new BigDecimal("100.00"));

            // Display balances
            System.out.println("\n--- ACCOUNT BALANCES ---");
            System.out.println("Account 1: " + account1.getBalance());
            System.out.println("Account 2: " + account2.getBalance());

            // Transaction history for account 1
            System.out.println("\n--- ACCOUNT 1 TRANSACTIONS ---");

            List<Transaction> account1Transactions =
                    bank.getTransactionsByAccountNumber("ACC10001");

            account1Transactions.forEach(transaction ->
                    System.out.println(
                            transaction.getTransactionType() + " | " +
                                    transaction.getAmount() + " | " +
                                    transaction.getTimestamp()
                    )
            );

            // Transaction history for account 2
            System.out.println("\n--- ACCOUNT 2 TRANSACTIONS ---");

            List<Transaction> account2Transactions =
                    bank.getTransactionsByAccountNumber("ACC10002");

            account2Transactions.forEach(transaction ->
                    System.out.println(
                            transaction.getTransactionType() + " | " +
                                    transaction.getAmount() + " | " +
                                    transaction.getTimestamp()
                    )
            );

            // All transactions belonging to the customer
            System.out.println("\n--- CUSTOMER TRANSACTION HISTORY ---");

            List<Transaction> customerTransactions =
                    bank.getCustomerTransactions(customer.getCustomerId());

            customerTransactions.forEach(transaction ->
                    System.out.println(
                            transaction.getAccountNumber() + " | " +
                                    transaction.getTransactionType() + " | " +
                                    transaction.getAmount()
                    )
            );

            System.out.println(
                    "Total customer transactions: " +
                            customerTransactions.size()
            );

            // Transaction count per account
            System.out.println("\n--- TRANSACTION COUNTS ---");

            System.out.println(
                    "Account 1: " + account1.getTransactionCount()
            );

            System.out.println(
                    "Account 2: " + account2.getTransactionCount()
            );

            // Test failed withdrawal
            System.out.println("\n--- FAILED WITHDRAWAL TEST ---");

            int previousCount = account1.getTransactionCount();
            BigDecimal previousBalance = account1.getBalance();

            try {
                account1.withdraw(new BigDecimal("1000.00"));
            } catch (IllegalArgumentException e) {
                System.out.println("Withdrawal rejected: " + e.getMessage());
            }

            System.out.println(
                    "Balance unchanged: " +
                            previousBalance.equals(account1.getBalance())
            );

            System.out.println(
                    "Transaction count unchanged: " +
                            (previousCount == account1.getTransactionCount())
            );

        } catch (IOException | com.opencsv.exceptions.CsvException e) {
            e.printStackTrace();
        }
    }
}
