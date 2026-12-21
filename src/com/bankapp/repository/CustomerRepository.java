package com.bankapp.repository;

import com.bankapp.model.Customer;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import java.nio.file.Files;
import java.io.IOException;
import java.util.stream.Collectors;

import com.opencsv.exceptions.CsvException;
public class CustomerRepository {
    private final Path path = Path.of("customers_500-v3.csv");


    public List<Customer> loadCustomers() throws IOException,CsvException{
        try (CSVReader reader = new CSVReaderBuilder(
                Files.newBufferedReader(path))
                .withSkipLines(1)
                .build()) {
            List<String[]> rows = reader.readAll();

            return rows.stream()
                    .map(csvRow -> new Customer(
                            csvRow[0],
                            csvRow[1],
                            csvRow[2],
                            csvRow[3],
                            csvRow[4],
                            csvRow[5],
                            csvRow[6],
                            csvRow[7],
                            LocalDate.parse(csvRow[8])
                    ))
                    .collect(Collectors.toList());
        }
    }

}
