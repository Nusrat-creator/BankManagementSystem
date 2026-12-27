package com.bankapp.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {

    private static final String URL =
            "jdbc:postgresql://localhost:5432/bankdb";

    private Database() {
    }

    public static Connection getConnection() throws SQLException {

        String username = System.getenv("BANK_DB_USER");
        String password = System.getenv("BANK_DB_PASSWORD");

        if (username == null || password == null) {
            throw new IllegalStateException(
                    "Database credentials are not configured"
            );
        }

        return DriverManager.getConnection(
                URL,
                username,
                password
        );
    }
}