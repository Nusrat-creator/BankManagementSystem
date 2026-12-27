package com.bankapp.repository;

import com.bankapp.exception.PersistenceException;
import com.bankapp.model.BankAccount;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** PostgreSQL persistence operations for bank accounts. */
public class BankAccountJdbcRepository {

    private static final String COLUMNS = "account_number, customer_id, account_type, balance, currency, status, created_at";

    public void insert(Connection connection, BankAccount account) throws SQLException {
        String sql = "INSERT INTO bank_accounts (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, account.getAccountNumber());
            statement.setString(2, account.getCustomerId());
            statement.setString(3, account.getAccountType());
            statement.setBigDecimal(4, account.getBalance());
            statement.setString(5, account.getCurrency());
            statement.setString(6, account.getStatus());
            statement.setTimestamp(7, Timestamp.valueOf(account.getCreatedAt()));
            statement.executeUpdate();
        }
    }

    public Optional<BankAccount> findByNumber(Connection connection, String accountNumber) throws SQLException {
        return find(connection, accountNumber, false);
    }

    public Optional<BankAccount> lockByNumber(Connection connection, String accountNumber) throws SQLException {
        return find(connection, accountNumber, true);
    }

    private Optional<BankAccount> find(Connection connection, String accountNumber, boolean forUpdate)
            throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM bank_accounts WHERE account_number = ?"
                + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, accountNumber);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public Optional<BankAccount> findByNumber(String accountNumber) {
        try (Connection connection = Database.getConnection()) {
            return findByNumber(connection, accountNumber);
        } catch (SQLException e) {
            throw new PersistenceException("Could not retrieve bank account", e);
        }
    }

    public List<BankAccount> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM bank_accounts ORDER BY account_number";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<BankAccount> accounts = new ArrayList<>();
            while (result.next()) accounts.add(map(result));
            return List.copyOf(accounts);
        } catch (SQLException e) {
            throw new PersistenceException("Could not retrieve bank accounts", e);
        }
    }

    public int count() {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM bank_accounts");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        } catch (SQLException e) {
            throw new PersistenceException("Could not count bank accounts", e);
        }
    }

    public void updateBalance(Connection connection, String accountNumber, BigDecimal balance) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE bank_accounts SET balance = ? WHERE account_number = ?")) {
            statement.setBigDecimal(1, balance);
            statement.setString(2, accountNumber);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Bank account disappeared during update: " + accountNumber);
            }
        }
    }

    public void updateStatus(Connection connection, String accountNumber, String status) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE bank_accounts SET status = ? WHERE account_number = ?")) {
            statement.setString(1, status);
            statement.setString(2, accountNumber);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Bank account disappeared during update: " + accountNumber);
            }
        }
    }

    private static BankAccount map(ResultSet result) throws SQLException {
        return new BankAccount(
                result.getString("account_number"),
                result.getString("customer_id"),
                result.getString("account_type"),
                result.getBigDecimal("balance"),
                result.getString("currency").trim(),
                result.getString("status"),
                result.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
