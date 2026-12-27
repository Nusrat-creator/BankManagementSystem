package com.bankapp;

import com.bankapp.http.BankHttpServer;
import com.bankapp.model.Customer;
import com.bankapp.repository.CustomerJdbcRepository;
import com.bankapp.repository.CustomerRepository;
import com.bankapp.repository.Database;
import com.bankapp.service.JdbcBankService;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/** PostgreSQL-backed application entry point. */
public class Main {

    public static void main(String[] args) throws Exception {
        // Creates missing tables/indexes but never drops or overwrites existing data.
        Database.initializeSchema();

        List<Customer> seedCustomers = new CustomerRepository().loadCustomers();
        CustomerJdbcRepository customerRepository = new CustomerJdbcRepository();
        for (Customer customer : seedCustomers) {
            customerRepository.insertIfAbsent(customer);
        }

        JdbcBankService bank = new JdbcBankService();
        if (bank.getCustomerCount() == 0) {
            throw new IllegalStateException("No customers are available in PostgreSQL or the bundled seed data.");
        }

        // Preserve the original ready-to-use demo account, but create it only on an empty account table.
        if (bank.getAccountCount() == 0) {
            String demoCustomerId = seedCustomers.get(0).getCustomerId();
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

        System.out.println("Storage mode: PostgreSQL (persistent)");
        System.out.println("Loaded customers: " + bank.getCustomerCount());
        System.out.println("Loaded accounts: " + bank.getAccountCount());
        System.out.println("Try GET http://localhost:" + server.getPort() + "/health");

        new CountDownLatch(1).await();
    }
}
