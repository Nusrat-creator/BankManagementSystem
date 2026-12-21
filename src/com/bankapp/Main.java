
package com.bankapp;

import com.bankapp.model.Customer;
import com.bankapp.model.BankAccount;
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
            Optional<Customer> result =
                    bank.findCustomerById(customers.get(0).getCustomerId());

            System.out.println("Bank customers: " + bank.getCustomerCount());

            result.ifPresent(customer ->
                    System.out.println(customer.getName())
            );

            // Open a bank account for the first customer
            Customer customer = customers.get(0);

            BankAccount account = bank.openAccount(
                    "ACC10001",
                    customer.getCustomerId(),
                    "SAVINGS",
                    new BigDecimal("500.00"),
                    "AZN",
                    "ACTIVE"
            );

            // Display account information
            System.out.println("\n--- BANK ACCOUNT ---");

            System.out.println("Account number: " + account.getAccountNumber());
            System.out.println("Customer ID: " + account.getCustomerId());
            System.out.println("Account type: " + account.getAccountType());
            System.out.println("Balance: " + account.getBalance());
            System.out.println("Currency: " + account.getCurrency());
            System.out.println("Status: " + account.getStatus());
            System.out.println("Created at: " + account.getCreatedAt());

            System.out.println("Total accounts: " + bank.getAccountCount());

        } catch (IOException | com.opencsv.exceptions.CsvException e) {
            e.printStackTrace();
        }
    }
}
