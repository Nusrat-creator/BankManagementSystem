package com.bankapp;

/** Dependency-free test runner used by scripts/test.sh on any JDK 21+ installation. */
public class AllTests {
    public static void main(String[] args) throws Exception {
        BankServiceTest.run();
        BankApiSmokeTest.run();
        System.out.println("All banking service and HTTP API tests passed.");
    }
}
