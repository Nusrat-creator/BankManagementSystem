package com.bankapp.service;

import com.bankapp.exception.AccountNotFoundException;
import com.bankapp.exception.CustomerNotFoundException;
import com.bankapp.exception.ResourceConflictException;
import com.bankapp.model.BankAccount;
import com.bankapp.model.Customer;
import com.bankapp.model.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Thread-safe, in-memory implementation of the banking service. */
public class Bank implements BankService {

    private final ConcurrentMap<String, Customer> customers = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, BankAccount> accounts = new ConcurrentHashMap<>();

    @Override
    public void addCustomer(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null");
        }

        Customer previous = customers.putIfAbsent(customer.getCustomerId(), customer);
        if (previous != null) {
            throw new ResourceConflictException(
                    "Customer ID already exists: " + customer.getCustomerId()
            );
        }
    }

    @Override
    public Optional<Customer> findCustomerById(String customerId) {
        validateIdentifier(customerId, "Customer ID");
        return Optional.ofNullable(customers.get(customerId));
    }

    @Override
    public int getCustomerCount() {
        return customers.size();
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

        if (!customers.containsKey(customerId)) {
            throw new CustomerNotFoundException("Customer not found: " + customerId);
        }

        if (status == null || status.isBlank()
                || !(status.equalsIgnoreCase("ACTIVE") || status.equalsIgnoreCase("BLOCKED"))) {
            throw new IllegalArgumentException("New account status must be ACTIVE or BLOCKED");
        }

        BankAccount account = new BankAccount(
                accountNumber,
                customerId,
                accountType,
                balance,
                currency,
                status,
                LocalDateTime.now()
        );

        BankAccount previous = accounts.putIfAbsent(accountNumber, account);
        if (previous != null) {
            throw new ResourceConflictException("Account number already exists: " + accountNumber);
        }
        return account;
    }

    @Override
    public Optional<BankAccount> findAccountByNumber(String accountNumber) {
        validateIdentifier(accountNumber, "Account number");
        return Optional.ofNullable(accounts.get(accountNumber));
    }

    @Override
    public List<BankAccount> getAllAccounts() {
        List<BankAccount> result = new ArrayList<>(accounts.values());
        result.sort(Comparator.comparing(BankAccount::getAccountNumber));
        return List.copyOf(result);
    }

    @Override
    public int getAccountCount() {
        return accounts.size();
    }

    @Override
    public List<Transaction> getTransactionsByAccountNumber(String accountNumber) {
        return requireAccount(accountNumber).getTransactions();
    }

    @Override
    public List<Transaction> getCustomerTransactions(String customerId) {
        validateIdentifier(customerId, "Customer ID");
        if (!customers.containsKey(customerId)) {
            throw new CustomerNotFoundException("Customer not found: " + customerId);
        }

        List<Transaction> result = new ArrayList<>();
        for (BankAccount account : accounts.values()) {
            if (account.getCustomerId().equals(customerId)) {
                result.addAll(account.getTransactions());
            }
        }
        result.sort(Comparator.comparing(Transaction::getTimestamp));
        return List.copyOf(result);
    }

    @Override
    public void depositToAccount(String accountNumber, BigDecimal amount) {
        requireAccount(accountNumber).deposit(amount);
    }

    @Override
    public void withdrawFromAccount(String accountNumber, BigDecimal amount) {
        requireAccount(accountNumber).withdraw(amount);
    }

    @Override
    public void transfer(
            String sourceAccountNumber,
            String destinationAccountNumber,
            BigDecimal amount
    ) {
        validateIdentifier(sourceAccountNumber, "Source account number");
        validateIdentifier(destinationAccountNumber, "Destination account number");

        if (sourceAccountNumber.equals(destinationAccountNumber)) {
            throw new IllegalArgumentException("Cannot transfer money to the same account");
        }
        validatePositiveAmount(amount);

        BankAccount source = requireAccount(sourceAccountNumber);
        BankAccount destination = requireAccount(destinationAccountNumber);

        if (!source.getCurrency().equals(destination.getCurrency())) {
            throw new IllegalArgumentException("Account currencies do not match");
        }

        // Lock accounts in a deterministic order to prevent opposite-direction deadlocks.
        BankAccount first = sourceAccountNumber.compareTo(destinationAccountNumber) < 0
                ? source : destination;
        BankAccount second = first == source ? destination : source;

        synchronized (first) {
            synchronized (second) {
                if (!"ACTIVE".equals(source.getStatus())
                        || !"ACTIVE".equals(destination.getStatus())) {
                    throw new IllegalStateException("Both accounts must be active");
                }
                if (source.getBalance().compareTo(amount) < 0) {
                    throw new com.bankapp.exception.InsufficientFundsException(
                            "Insufficient funds in account: " + sourceAccountNumber
                    );
                }

                // All conditions are checked before either account is mutated.
                source.withdraw(amount, "TRANSFER_OUT", "Transfer to " + destinationAccountNumber);
                destination.deposit(amount, "TRANSFER_IN", "Transfer from " + sourceAccountNumber);
            }
        }
    }

    @Override
    public void changeAccountStatus(String accountNumber, String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Account status cannot be empty");
        }
        String normalized = status.trim().toUpperCase();
        if (!normalized.equals("ACTIVE") && !normalized.equals("BLOCKED")) {
            throw new IllegalArgumentException("Status must be ACTIVE or BLOCKED");
        }
        requireAccount(accountNumber).changeStatus(normalized);
    }

    @Override
    public void closeAccount(String accountNumber) {
        requireAccount(accountNumber).close();
    }

    private BankAccount requireAccount(String accountNumber) {
        validateIdentifier(accountNumber, "Account number");
        BankAccount account = accounts.get(accountNumber);
        if (account == null) {
            throw new AccountNotFoundException("Account not found: " + accountNumber);
        }
        return account;
    }

    private static void validateIdentifier(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty");
        }
    }

    private static void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }
}
