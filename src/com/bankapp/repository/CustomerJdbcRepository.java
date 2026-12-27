package com.bankapp.repository;

import com.bankapp.exception.PersistenceException;
import com.bankapp.model.Customer;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** PostgreSQL persistence operations for customers. */
public class CustomerJdbcRepository {

    private static final String INSERT_SQL = """
            INSERT INTO customers
                (customer_id, name, surname, father_name, gender, home_address,
                 phone_number, email, date_of_birth)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    public void insert(Customer customer) {
        try (Connection connection = Database.getConnection()) {
            insert(connection, customer);
        } catch (SQLException e) {
            throw new PersistenceException("Could not save customer", e);
        }
    }

    /** Inserts a seed customer only when its ID is not already present. */
    public boolean insertIfAbsent(Customer customer) {
        String sql = INSERT_SQL + " ON CONFLICT (customer_id) DO NOTHING";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, customer);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new PersistenceException("Could not initialize customer data", e);
        }
    }

    public void insert(Connection connection, Customer customer) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            bind(statement, customer);
            statement.executeUpdate();
        }
    }

    public Optional<Customer> findById(String customerId) {
        String sql = "SELECT customer_id, name, surname, father_name, gender, home_address, "
                + "phone_number, email, date_of_birth FROM customers WHERE customer_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customerId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException("Could not retrieve customer", e);
        }
    }

    public boolean exists(Connection connection, String customerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM customers WHERE customer_id = ?")) {
            statement.setString(1, customerId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public int count() {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM customers");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        } catch (SQLException e) {
            throw new PersistenceException("Could not count customers", e);
        }
    }

    private static void bind(PreparedStatement statement, Customer customer) throws SQLException {
        if (customer == null) throw new IllegalArgumentException("Customer cannot be null");
        statement.setString(1, customer.getCustomerId());
        statement.setString(2, customer.getName());
        statement.setString(3, customer.getSurname());
        statement.setString(4, customer.getFatherName());
        statement.setString(5, customer.getGender());
        statement.setString(6, customer.getHomeAddress());
        statement.setString(7, customer.getPhoneNumber());
        statement.setString(8, customer.getEmail());
        if (customer.getDateOfBirth() == null) statement.setNull(9, java.sql.Types.DATE);
        else statement.setDate(9, Date.valueOf(customer.getDateOfBirth()));
    }

    private static Customer map(ResultSet result) throws SQLException {
        Date date = result.getDate("date_of_birth");
        return new Customer(
                result.getString("name"),
                result.getString("surname"),
                result.getString("father_name"),
                result.getString("customer_id"),
                result.getString("gender"),
                result.getString("home_address"),
                result.getString("phone_number"),
                result.getString("email"),
                date == null ? null : date.toLocalDate()
        );
    }
}
