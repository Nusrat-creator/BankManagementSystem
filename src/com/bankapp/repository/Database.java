package com.bankapp.repository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Central PostgreSQL connection and schema initialization. */
public final class Database {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/bankdb";
    private static final String SCHEMA_RESOURCE = "/db/schema.sql";

    private Database() { }

    public static Connection getConnection() throws SQLException {
        String url = environmentOrDefault("BANK_DB_URL", DEFAULT_URL);
        String username = System.getenv("BANK_DB_USER");
        String password = System.getenv("BANK_DB_PASSWORD");

        if (username == null || username.isBlank()) {
            throw new IllegalStateException("BANK_DB_USER environment variable is not configured");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("BANK_DB_PASSWORD environment variable is not configured");
        }

        try {
            // Explicit loading also works when the application is packaged as a shaded JAR.
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL JDBC driver is missing from the application classpath", e);
        }

        return DriverManager.getConnection(url, username, password);
    }

    /** Creates the required tables and indexes without dropping existing data. */
    public static void initializeSchema() {
        String schema;
        try (InputStream input = Database.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("Database schema resource is missing: " + SCHEMA_RESOURCE);
            }
            schema = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the database schema", e);
        }

        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            for (String sql : schema.split(";")) {
                String command = sql.trim();
                if (!command.isEmpty()) {
                    statement.execute(command);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not initialize PostgreSQL schema: " + e.getMessage(), e);
        }
    }

    private static String environmentOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
