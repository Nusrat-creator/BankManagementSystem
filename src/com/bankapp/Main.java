package com.bankapp;

import com.bankapp.http.BankHttpServer;
import com.bankapp.model.Customer;
import com.bankapp.repository.CustomerRepository;
import com.bankapp.service.Bank;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/** Application entry point for the in-memory banking service. */
public class Main {

    public static void main(String[] args) throws Exception {
        List<Customer> customers = new CustomerRepository().loadCustomers();
        Bank bank = new Bank();
        customers.forEach(bank::addCustomer);
        System.out.println("Storage mode: in-memory (data resets when the application stops)");

        if (bank.getCustomerCount() == 0) {
            throw new IllegalStateException("No customers are available. Check data/customers.csv.");
        }

        // Create a starter account once so the API can be tried immediately.
        if (bank.getAccountCount() == 0) {
            String demoCustomerId = customers.get(0).getCustomerId();
            if (bank.findCustomerById(demoCustomerId).isPresent()) {
                bank.openAccount(
                        "ACC-10001",
                        demoCustomerId,
                        "SAVINGS",
                        new BigDecimal("1000.00"),
                        "AZN",
                        "ACTIVE"
                );
            }
        }

        BankHttpServer server = new BankHttpServer(bank);
        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "bank-shutdown"));
        System.out.println("Loaded customers: " + bank.getCustomerCount());
        System.out.println("Loaded accounts: " + bank.getAccountCount());
        System.out.println("Try GET http://localhost:" + server.getPort() + "/health");

        // Keep the process alive until Ctrl+C triggers the shutdown hook.
        new CountDownLatch(1).await();
    }
}
