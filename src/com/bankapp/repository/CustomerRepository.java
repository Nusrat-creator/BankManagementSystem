package com.bankapp.repository;

import com.bankapp.model.Customer;
import com.bankapp.util.CsvReader;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Loads the synthetic demo customers bundled with the application. */
public class CustomerRepository {

    private final String resourcePath;

    public CustomerRepository() {
        this("/data/customers.csv");
    }

    public CustomerRepository(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    public List<Customer> loadCustomers() throws IOException {
        InputStream stream = CustomerRepository.class.getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new IOException("Customer CSV resource not found: " + resourcePath);
        }

        try (InputStream input = stream;
             InputStreamReader inputReader = new InputStreamReader(input, StandardCharsets.UTF_8)) {

            List<String[]> rows = CsvReader.readAll(inputReader);
            if (rows.isEmpty()) return List.of();

            List<Customer> customers = new ArrayList<>();
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length != 9) {
                    throw new IOException("Invalid customer CSV row at line " + (i + 1));
                }

                try {
                    customers.add(new Customer(
                            row[0], row[1], row[2], row[3], row[4],
                            row[5], row[6], row[7],
                            row[8].isBlank() ? null : LocalDate.parse(row[8])
                    ));
                } catch (RuntimeException e) {
                    throw new IOException("Invalid customer CSV data at line " + (i + 1), e);
                }
            }
            return List.copyOf(customers);
        }
    }
}
