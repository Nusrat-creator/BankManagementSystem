# Banking Management System

A small Java banking application demonstrating customer loading from a CSV file and in-memory customer and account management. The current entry point loads customers, adds them to a `Bank`, looks up the first customer, and opens an example savings account.

## Requirements

- JDK 25 or later. The Maven compiler release is configured as `25` in `pom.xml`.
- Apache Maven 3.x.

## Build and run

From the project root, compile the application and resolve its dependencies with Maven:

```shell
mvn clean compile
```

To run the current demonstration, open the project in an IDE such as IntelliJ IDEA, allow it to import the Maven project, and run `com.bankapp.Main`. Run it with the project root as the working directory: the customer repository currently resolves `customers_500-v3.csv` relative to that directory.

The application prints the number of loaded customers and a short sample, then demonstrates customer lookup and opens one in-memory account. It is not yet a persistent banking application: accounts created by the demo are not saved to a file or database.

## Project layout

```text
BankManagementSystem/
├── pom.xml
├── README.md
├── customers_500-v3.csv
├── bank_accounts_500.csv
├── transactions.csv
└── src/
    └── com/
        └── bankapp/
            ├── Main.java
            ├── model/
            │   ├── BankAccount.java
            │   └── Customer.java
            ├── repository/
            │   └── CustomerRepository.java
            └── service/
                └── Bank.java
```

`src` is configured as the Maven source directory. Java packages follow the same hierarchy:

- `com.bankapp.Main` is the application entry point and wires together the repository and service for the demo.
- `com.bankapp.model.Customer` represents customer identity and contact information, including a `LocalDate` date of birth.
- `com.bankapp.model.BankAccount` represents an account and includes basic positive-amount deposit and withdrawal operations. Money is represented with `BigDecimal`.
- `com.bankapp.repository.CustomerRepository` reads customer rows from CSV and converts each row into a `Customer`.
- `com.bankapp.service.Bank` keeps customers and accounts in in-memory maps, checks for duplicate IDs/account numbers, supports lookups, and opens accounts for known customers.

## CSV data files

The repository currently contains three CSV datasets:

| File | Header fields | Current use |
| --- | --- | --- |
| `customers_500-v3.csv` | `name`, `Surname`, `father name`, `unique id`, `gender`, `homeadress`, `phoneNumber`, `email`, `dateOfBirth` | Loaded by `CustomerRepository`. The first line is treated as a header and skipped. |
| `bank_accounts_500.csv` | `accountNumber`, `customerId`, `accountType`, `balance`, `currency`, `status`, `createdAt` | Present as sample data; no account CSV reader/writer is implemented yet. |
| `transactions.csv` | `transactionId`, `accountNumber`, `transactionType`, `amount`, `timestamp`, `description` | Present as sample data; transaction models and CSV processing are not implemented yet. |

The customer CSV's `dateOfBirth` value is parsed with `LocalDate.parse`, so it is expected in ISO format (`yyyy-MM-dd`). The account dataset uses the same date format for `createdAt`; transaction timestamps use an ISO local date-time format. Numeric values in these files use a decimal point. The customer address field may contain commas and is quoted in the CSV; use a CSV parser rather than splitting rows on commas.

CSV files are currently read-only inputs from the application's perspective. `CustomerRepository` reads all rows into memory, skips one header line, and maps the columns by position. The current implementation assumes each row has all expected columns and valid values; malformed or incomplete rows can cause parsing errors. Keep the header and column order aligned with the mapping unless the repository is updated.

## OpenCSV dependency

The project uses **OpenCSV**, an external Java library, to parse CSV data. It is managed by Maven in `pom.xml`, so there is no need to download or copy the library manually:

```xml
<dependency>
    <groupId>com.opencsv</groupId>
    <artifactId>opencsv</artifactId>
    <version>5.9</version>
</dependency>
```

`CustomerRepository` uses OpenCSV's `CSVReader` and `CSVReaderBuilder`. OpenCSV handles CSV quoting and embedded commas, while Maven downloads OpenCSV and its transitive dependencies and makes them available on the project's compile/runtime classpath.

## Current scope and next implementation steps

Implemented now:

- Load customer records from `customers_500-v3.csv`.
- Add customers to an in-memory bank and find them by customer ID.
- Open an account for an existing customer and find accounts by account number.
- Deposit to and withdraw from a `BankAccount` with basic amount and balance checks.

Not implemented yet:

- Reading or writing `bank_accounts_500.csv` and `transactions.csv`.
- Transaction processing, transfers, persistence, or a user interface.
- Automated tests and robust validation/reporting for malformed CSV rows.
