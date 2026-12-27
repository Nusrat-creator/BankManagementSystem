package com.bankapp.repository;

import com.bankapp.exception.PersistenceException;
import com.bankapp.model.Transaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** PostgreSQL persistence operations for account transactions. */
public class TransactionJdbcRepository {

    public void insert(Connection connection, Transaction transaction) throws SQLException {
        String sql = "INSERT INTO transactions "
                + "(transaction_id, account_number, transaction_type, amount, occurred_at, description) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, transaction.getTransactionId());
            statement.setString(2, transaction.getAccountNumber());
            statement.setString(3, transaction.getTransactionType());
            statement.setBigDecimal(4, transaction.getAmount());
            statement.setTimestamp(5, Timestamp.valueOf(transaction.getTimestamp()));
            statement.setString(6, transaction.getDescription());
            statement.executeUpdate();
        }
    }

    public List<Transaction> findByAccountNumber(String accountNumber) {
        String sql = "SELECT transaction_id, account_number, transaction_type, amount, occurred_at, description "
                + "FROM transactions WHERE account_number = ? ORDER BY occurred_at, transaction_id";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, accountNumber);
            try (ResultSet result = statement.executeQuery()) {
                return mapAll(result);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Could not retrieve account transactions", e);
        }
    }

    public List<Transaction> findByCustomerId(String customerId) {
        String sql = "SELECT t.transaction_id, t.account_number, t.transaction_type, t.amount, "
                + "t.occurred_at, t.description FROM transactions t "
                + "JOIN bank_accounts a ON a.account_number = t.account_number "
                + "WHERE a.customer_id = ? ORDER BY t.occurred_at, t.transaction_id";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customerId);
            try (ResultSet result = statement.executeQuery()) {
                return mapAll(result);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Could not retrieve customer transactions", e);
        }
    }

    private static List<Transaction> mapAll(ResultSet result) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        while (result.next()) {
            transactions.add(new Transaction(
                    result.getString("transaction_id"),
                    result.getString("account_number"),
                    result.getString("transaction_type"),
                    result.getBigDecimal("amount"),
                    result.getTimestamp("occurred_at").toLocalDateTime(),
                    result.getString("description")
            ));
        }
        return List.copyOf(transactions);
    }
}
