package com.bankapp;

import com.bankapp.exception.InsufficientFundsException;
import com.bankapp.exception.ResourceConflictException;
import com.bankapp.model.BankAccount;
import com.bankapp.model.Customer;
import com.bankapp.service.Bank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Dependency-free executable tests for the in-memory service and concurrency behavior. */
public final class BankServiceTest {

    private BankServiceTest() { }

    public static void run() throws Exception {
        testBundledCustomerCsv();
        testCsvQuotedFields();
        testDepositAndWithdrawal();
        testInsufficientFundsDoesNotMutateAccount();
        testDuplicateAccountIsRejected();
        testTransferAndFailedTransfer();
        testBlockedAndClosedAccounts();
        testConcurrentWithdrawals();
        testConcurrentOppositeTransfers();
    }

    private static void testBundledCustomerCsv() throws Exception {
        var customers = new com.bankapp.repository.CustomerRepository().loadCustomers();
        check(customers.size() == 4, "bundled demo CSV should load four synthetic customers");
        check(customers.get(0).getCustomerId().equals("CUST-0001"), "first demo customer ID");
    }

    private static void testCsvQuotedFields() throws Exception {
        String csv = "id,address,note\r\n1,\"10 Main Street, Apt 2\",\"He said \"\"hello\"\"\"\r\n";
        var rows = com.bankapp.util.CsvReader.readAll(new java.io.StringReader(csv));
        check(rows.size() == 2, "CSV reader should parse header and data rows");
        check(rows.get(1)[1].equals("10 Main Street, Apt 2"), "CSV reader should preserve quoted commas");
        check(rows.get(1)[2].equals("He said \"hello\""), "CSV reader should unescape doubled quotes");
    }

    private static void testDepositAndWithdrawal() {
        Bank bank = newBank();
        BankAccount account = bank.openAccount("A-1", "C-1", "SAVINGS",
                new BigDecimal("100.00"), "AZN", "ACTIVE");
        bank.depositToAccount("A-1", new BigDecimal("25.00"));
        bank.withdrawFromAccount("A-1", new BigDecimal("10.00"));
        equal("115.00", account.getBalance().toPlainString(), "deposit and withdrawal balance");
        check(account.getTransactionCount() == 2, "two transactions should be recorded");
    }

    private static void testInsufficientFundsDoesNotMutateAccount() {
        Bank bank = newBank();
        BankAccount account = bank.openAccount("A-1", "C-1", "SAVINGS",
                new BigDecimal("20.00"), "AZN", "ACTIVE");
        expect(InsufficientFundsException.class,
                () -> bank.withdrawFromAccount("A-1", new BigDecimal("21.00")));
        equal("20.00", account.getBalance().toPlainString(), "failed withdrawal balance");
        check(account.getTransactionCount() == 0, "failed withdrawal must not create a transaction");
    }

    private static void testDuplicateAccountIsRejected() {
        Bank bank = newBank();
        bank.openAccount("A-1", "C-1", "SAVINGS", BigDecimal.ZERO, "AZN", "ACTIVE");
        expect(ResourceConflictException.class,
                () -> bank.openAccount("A-1", "C-1", "CURRENT", BigDecimal.ZERO, "AZN", "ACTIVE"));
    }

    private static void testTransferAndFailedTransfer() {
        Bank bank = newBank();
        BankAccount source = bank.openAccount("A-1", "C-1", "SAVINGS",
                new BigDecimal("100.00"), "AZN", "ACTIVE");
        BankAccount destination = bank.openAccount("A-2", "C-1", "CURRENT",
                new BigDecimal("50.00"), "AZN", "ACTIVE");

        bank.transfer("A-1", "A-2", new BigDecimal("30.00"));
        equal("70.00", source.getBalance().toPlainString(), "source balance after transfer");
        equal("80.00", destination.getBalance().toPlainString(), "destination balance after transfer");
        check(source.getTransactions().get(0).getTransactionType().equals("TRANSFER_OUT"),
                "source transfer transaction type");
        check(destination.getTransactions().get(0).getTransactionType().equals("TRANSFER_IN"),
                "destination transfer transaction type");

        int sourceCount = source.getTransactionCount();
        int destinationCount = destination.getTransactionCount();
        expect(InsufficientFundsException.class,
                () -> bank.transfer("A-1", "A-2", new BigDecimal("1000.00")));
        equal("70.00", source.getBalance().toPlainString(), "source unchanged after failed transfer");
        equal("80.00", destination.getBalance().toPlainString(), "destination unchanged after failed transfer");
        check(source.getTransactionCount() == sourceCount, "failed transfer creates no source transaction");
        check(destination.getTransactionCount() == destinationCount, "failed transfer creates no destination transaction");
    }

    private static void testBlockedAndClosedAccounts() {
        Bank bank = newBank();
        BankAccount account = bank.openAccount("A-1", "C-1", "SAVINGS",
                BigDecimal.ZERO, "AZN", "ACTIVE");
        bank.changeAccountStatus("A-1", "BLOCKED");
        expect(IllegalStateException.class, () -> bank.depositToAccount("A-1", BigDecimal.ONE));
        bank.changeAccountStatus("A-1", "ACTIVE");
        bank.closeAccount("A-1");
        check(account.getStatus().equals("CLOSED"), "account status should be CLOSED");
        expect(IllegalStateException.class, () -> bank.changeAccountStatus("A-1", "ACTIVE"));
    }

    private static void testConcurrentWithdrawals() throws Exception {
        Bank bank = newBank();
        BankAccount account = bank.openAccount("A-1", "C-1", "SAVINGS",
                new BigDecimal("250.00"), "AZN", "ACTIVE");
        int workers = 16;
        int operations = 250;
        ExecutorService executor = Executors.newFixedThreadPool(workers);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successful = new AtomicInteger();

        for (int i = 0; i < operations; i++) {
            executor.submit(() -> {
                try {
                    start.await();
                    bank.withdrawFromAccount("A-1", BigDecimal.ONE);
                    successful.incrementAndGet();
                } catch (InsufficientFundsException ignored) {
                    // Expected after the account balance reaches zero.
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });
        }

        start.countDown();
        executor.shutdown();
        check(executor.awaitTermination(20, TimeUnit.SECONDS), "withdrawal test timed out");
        check(successful.get() == 250, "all 250 withdrawals should succeed");
        equal("0.00", account.getBalance().toPlainString(), "balance after concurrent withdrawals");
        check(account.getTransactionCount() == 250, "all successful withdrawals should be recorded");
    }

    private static void testConcurrentOppositeTransfers() throws Exception {
        Bank bank = newBank();
        BankAccount first = bank.openAccount("A-1", "C-1", "SAVINGS",
                new BigDecimal("1000.00"), "AZN", "ACTIVE");
        BankAccount second = bank.openAccount("A-2", "C-1", "CURRENT",
                new BigDecimal("1000.00"), "AZN", "ACTIVE");
        ExecutorService executor = Executors.newFixedThreadPool(12);
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < 100; i++) {
            executor.submit(() -> {
                await(start);
                bank.transfer("A-1", "A-2", BigDecimal.ONE);
            });
            executor.submit(() -> {
                await(start);
                bank.transfer("A-2", "A-1", BigDecimal.ONE);
            });
        }
        start.countDown();
        executor.shutdown();
        check(executor.awaitTermination(20, TimeUnit.SECONDS), "opposite transfers deadlocked or timed out");
        equal("1000.00", first.getBalance().toPlainString(), "first balance after opposite transfers");
        equal("1000.00", second.getBalance().toPlainString(), "second balance after opposite transfers");
        check(first.getTransactionCount() == 200, "first account should record 200 transfer legs");
        check(second.getTransactionCount() == 200, "second account should record 200 transfer legs");
    }

    private static void await(CountDownLatch start) {
        try {
            start.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private static Bank newBank() {
        Bank bank = new Bank();
        bank.addCustomer(new Customer("Alex", "Example", "", "C-1", "", "", "", "", LocalDate.of(1998, 1, 1)));
        return bank;
    }

    private static void equal(String expected, String actual, String label) {
        check(expected.equals(actual), label + ": expected " + expected + " but got " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expect(Class<? extends Throwable> expected, Runnable action) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) return;
            throw new AssertionError("Expected " + expected.getSimpleName() + " but got " + actual, actual);
        }
        throw new AssertionError("Expected " + expected.getSimpleName() + " but no exception was thrown");
    }
}
