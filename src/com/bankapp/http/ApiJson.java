package com.bankapp.http;

import com.bankapp.model.BankAccount;
import com.bankapp.model.Customer;
import com.bankapp.model.Transaction;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Converts domain objects into JSON-compatible maps and lists. */
final class ApiJson {

    private ApiJson() { }

    static Map<String, Object> customer(Customer customer) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("customerId", customer.getCustomerId());
        value.put("name", customer.getName());
        value.put("surname", customer.getSurname());
        value.put("fatherName", customer.getFatherName());
        value.put("gender", customer.getGender());
        value.put("homeAddress", customer.getHomeAddress());
        value.put("phoneNumber", customer.getPhoneNumber());
        value.put("email", customer.getEmail());
        value.put("dateOfBirth", customer.getDateOfBirth() == null ? null : customer.getDateOfBirth().toString());
        return value;
    }

    static Map<String, Object> account(BankAccount account) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("accountNumber", account.getAccountNumber());
        value.put("customerId", account.getCustomerId());
        value.put("accountType", account.getAccountType());
        value.put("balance", account.getBalance());
        value.put("currency", account.getCurrency());
        value.put("status", account.getStatus());
        value.put("createdAt", account.getCreatedAt().toString());
        return value;
    }

    static List<Map<String, Object>> accounts(List<BankAccount> accounts) {
        return accounts.stream().map(ApiJson::account).toList();
    }

    static Map<String, Object> transaction(Transaction transaction) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("transactionId", transaction.getTransactionId());
        value.put("accountNumber", transaction.getAccountNumber());
        value.put("transactionType", transaction.getTransactionType());
        value.put("amount", transaction.getAmount());
        value.put("timestamp", transaction.getTimestamp().toString());
        value.put("description", transaction.getDescription());
        return value;
    }

    static List<Map<String, Object>> transactions(List<Transaction> transactions) {
        return transactions.stream().map(ApiJson::transaction).toList();
    }
}
