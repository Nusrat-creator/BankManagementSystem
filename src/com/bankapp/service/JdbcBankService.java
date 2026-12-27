package com.bankapp.service;

import com.bankapp.exception.AccountNotFoundException;
import com.bankapp.exception.CustomerNotFoundException;
import com.bankapp.exception.InsufficientFundsException;
import com.bankapp.exception.PersistenceException;
import com.bankapp.exception.ResourceConflictException;
import com.bankapp.model.BankAccount;
import com.bankapp.model.Customer;
import com.bankapp.model.Transaction;
import com.bankapp.repository.BankAccountJdbcRepository;
import com.bankapp.repository.CustomerJdbcRepository;
import com.bankapp.repository.Database;
import com.bankapp.repository.TransactionJdbcRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * PostgreSQL-backed banking service. Every balance-changing operation is a
 * database transaction; account rows are locked to protect concurrent requests.
 */
public class JdbcBankService implements BankService {

    private final CustomerJdbcRepository customers = new CustomerJdbcRepository();
    private final BankAccountJdbcRepository accounts = new BankAccountJdbcRepository();
    private final TransactionJdbcRepository transactions = new TransactionJdbcRepository();

    @Override
    public void addCustomer(Customer customer) {
        inTransaction(connection -> {
            customers.insert(connection, customer);
            return null;
        });
    }

    @Override
    public Optional<Customer> findCustomerById(String customerId) {
        validateIdentifier(customerId, "Customer ID");
        return customers.findById(customerId.trim());
    }

    @Override
    public int getCustomerCount() {
        return customers.count();
    }

    @Override
    public BankAccount openAccount(
            String accountNumber,
            String customerId,
            String accountType,
            BigDecimal balance,
            String currency,
            String status
    ) {
        validateIdentifier(accountNumber, "Account number");
        validateIdentifier(customerId, "Customer ID");
        if (status == null || status.isBlank()
                || !(status.equalsIgnoreCase("ACTIVE") || status.equalsIgnoreCase("BLOCKED"))) {
            throw new IllegalArgumentException("New account status must be ACTIVE or BLOCKED");
        }

        BankAccount account = new BankAccount(
                accountNumber.trim(), customerId.trim(), accountType, normalizeBalance(balance),
                currency, status, LocalDateTime.now()
        );

        return inTransaction(connection -> {
            if (!customers.exists(connection, account.getCustomerId())) {
                throw new CustomerNotFoundException("Customer not found: " + account.getCustomerId());
            }
            accounts.insert(connection, account);
            return account;
        });
    }

    @Override
    public Optional<BankAccount> findAccountByNumber(String accountNumber) {
        validateIdentifier(accountNumber, "Account number");
        return accounts.findByNumber(accountNumber.trim());
    }

    @Override
    public List<BankAccount> getAllAccounts() {
        return accounts.findAll();
    }

    @Override
    public int getAccountCount() {
        return accounts.count();
    }

    @Override
    public List<Transaction> getTransactionsByAccountNumber(String accountNumber) {
        validateIdentifier(accountNumber, "Account number");
        String normalized = accountNumber.trim();
        if (accounts.findByNumber(normalized).isEmpty()) {
            throw new AccountNotFoundException("Account not found: " + normalized);
        }
        return transactions.findByAccountNumber(normalized);
    }

    @Override
    public List<Transaction> getCustomerTransactions(String customerId) {
        validateIdentifier(customerId, "Customer ID");
        String normalized = customerId.trim();
        if (findCustomerById(normalized).isEmpty()) {
            throw new CustomerNotFoundException("Customer not found: " + normalized);
        }
        return transactions.findByCustomerId(normalized);
    }

    @Override
    public void depositToAccount(String accountNumber, BigDecimal amount) {
        validateIdentifier(accountNumber, "Account number");
        BigDecimal money = normalizeMoney(amount);
        inTransaction(connection -> {
            BankAccount account = requireLockedAccount(connection, accountNumber.trim());
            account.deposit(money);
            Transaction transaction = account.getTransactions().get(0);
            accounts.updateBalance(connection, account.getAccountNumber(), account.getBalance());
            transactions.insert(connection, transaction);
            return null;
        });
    }

    @Override
    public void withdrawFromAccount(String accountNumber, BigDecimal amount) {
        validateIdentifier(accountNumber, "Account number");
        BigDecimal money = normalizeMoney(amount);
        inTransaction(connection -> {
            BankAccount account = requireLockedAccount(connection, accountNumber.trim());
            account.withdraw(money);
            Transaction transaction = account.getTransactions().get(0);
            accounts.updateBalance(connection, account.getAccountNumber(), account.getBalance());
            transactions.insert(connection, transaction);
            return null;
        });
    }

    @Override
    public void transfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amount) {
        validateIdentifier(sourceAccountNumber, "Source account number");
        validateIdentifier(destinationAccountNumber, "Destination account number");
        String sourceNumber = sourceAccountNumber.trim();
        String destinationNumber = destinationAccountNumber.trim();

        if (sourceNumber.equals(destinationNumber)) {
            throw new IllegalArgumentException("Cannot transfer money to the same account");
        }
        BigDecimal money = normalizeMoney(amount);

        inTransaction(connection -> {
            // Check each identifier before locking, preserving useful not-found errors.
            if (accounts.findByNumber(connection, sourceNumber).isEmpty()) {
                throw new AccountNotFoundException("Account not found: " + sourceNumber);
            }
            if (accounts.findByNumber(connection, destinationNumber).isEmpty()) {
                throw new AccountNotFoundException("Account not found: " + destinationNumber);
            }

            // All transfers acquire row locks in the same order, preventing lock-order deadlocks.
            String firstNumber = sourceNumber.compareTo(destinationNumber) < 0
                    ? sourceNumber : destinationNumber;
            String secondNumber = firstNumber.equals(sourceNumber) ? destinationNumber : sourceNumber;
            BankAccount first = requireLockedAccount(connection, firstNumber);
            BankAccount second = requireLockedAccount(connection, secondNumber);
            BankAccount source = firstNumber.equals(sourceNumber) ? first : second;
            BankAccount destination = firstNumber.equals(destinationNumber) ? first : second;

            if (!source.getCurrency().equals(destination.getCurrency())) {
                throw new IllegalArgumentException("Account currencies do not match");
            }
            if (!"ACTIVE".equals(source.getStatus()) || !"ACTIVE".equals(destination.getStatus())) {
                throw new IllegalStateException("Both accounts must be active");
            }
            if (source.getBalance().compareTo(money) < 0) {
                throw new InsufficientFundsException("Insufficient funds in account: " + sourceNumber);
            }

            source.withdraw(money, "TRANSFER_OUT", "Transfer to " + destinationNumber);
            destination.deposit(money, "TRANSFER_IN", "Transfer from " + sourceNumber);

            accounts.updateBalance(connection, sourceNumber, source.getBalance());
            accounts.updateBalance(connection, destinationNumber, destination.getBalance());
            transactions.insert(connection, source.getTransactions().get(0));
            transactions.insert(connection, destination.getTransactions().get(0));
            return null;
        });
    }

    @Override
    public void changeAccountStatus(String accountNumber, String status) {
        validateIdentifier(accountNumber, "Account number");
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Account status cannot be empty");
        }
        String normalized = status.trim().toUpperCase();
        if (!normalized.equals("ACTIVE") && !normalized.equals("BLOCKED")) {
            throw new IllegalArgumentException("Status must be ACTIVE or BLOCKED");
        }

        inTransaction(connection -> {
            BankAccount account = requireLockedAccount(connection, accountNumber.trim());
            account.changeStatus(normalized);
            accounts.updateStatus(connection, account.getAccountNumber(), account.getStatus());
            return null;
        });
    }

    @Override
    public void closeAccount(String accountNumber) {
        validateIdentifier(accountNumber, "Account number");
        inTransaction(connection -> {
            BankAccount account = requireLockedAccount(connection, accountNumber.trim());
            account.close();
            accounts.updateStatus(connection, account.getAccountNumber(), account.getStatus());
            return null;
        });
    }

    private BankAccount requireLockedAccount(Connection connection, String accountNumber) throws SQLException {
        return accounts.lockByNumber(connection, accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));
    }

    private static BigDecimal normalizeBalance(BigDecimal balance) {
        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Account balance cannot be negative or null");
        }
        try {
            return balance.setScale(4, java.math.RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Balance cannot have more than 4 decimal places", e);
        }
    }

    private static BigDecimal normalizeMoney(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        try {
            return amount.setScale(4, java.math.RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Amount cannot have more than 4 decimal places", e);
        }
    }

    private static void validateIdentifier(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty");
        }
    }

    private <T> T inTransaction(SqlWork<T> work) {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException e) {
                rollbackQuietly(connection, e);
                throw translate(e);
            } catch (RuntimeException e) {
                rollbackQuietly(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private static void rollbackQuietly(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }

    private static RuntimeException translate(SQLException exception) {
        if ("23505".equals(exception.getSQLState())) {
            return new ResourceConflictException("A resource with this identifier already exists");
        }
        return new PersistenceException("Database operation failed: " + exception.getMessage(), exception);
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }
}
