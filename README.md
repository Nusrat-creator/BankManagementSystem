# Banking Management System

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14+-336791?logo=postgresql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9+-C71A36?logo=apachemaven&logoColor=white)
![License](https://img.shields.io/badge/license-not%20specified-lightgrey)

A complete educational banking backend written in Java. The application provides persistent customers, bank accounts, deposits, withdrawals, transfers, account status management, and account-level or customer-level transaction histories through a dependency-light HTTP/JSON API.

The primary application mode uses PostgreSQL through JDBC. A thread-safe in-memory `Bank` implementation remains in the project for isolated service testing and can also support the HTTP API in tests.

> **Educational project notice:** This application is not a production banking platform. It deliberately does not provide authentication, authorization, HTTPS/TLS termination, password or API-key management, rate limiting, fraud detection, regulatory audit controls, or idempotency keys for financial operations.

## Table of contents

- [What the system does](#what-the-system-does)
- [Technology stack](#technology-stack)
- [Requirements](#requirements)
- [Quick start](#quick-start)
- [Database setup](#database-setup)
- [Configuration](#configuration)
- [Running the application](#running-the-application)
- [HTTP API](#http-api)
- [Request and response examples](#request-and-response-examples)
- [Data model](#data-model)
- [Architecture](#architecture)
- [Persistence and transaction behavior](#persistence-and-transaction-behavior)
- [Seed data](#seed-data)
- [Testing](#testing)
- [Project structure](#project-structure)
- [Using IntelliJ IDEA](#using-intellij-idea)
- [Troubleshooting](#troubleshooting)
- [Security and production gaps](#security-and-production-gaps)

## What the system does

- Stores customers, accounts, and transactions in PostgreSQL.
- Creates required database tables and indexes automatically on startup.
- Preserves existing data across application restarts.
- Seeds four synthetic demo customers from a bundled CSV file.
- Creates a demo savings account when both the customer table and account table are ready and the account table is empty.
- Supports account creation for existing customers.
- Supports deposits and withdrawals with positive-money validation.
- Supports transfers between two active accounts in the same currency.
- Records one immutable transaction for each successful deposit or withdrawal.
- Records `TRANSFER_OUT` and `TRANSFER_IN` transaction legs for every successful transfer.
- Blocks or reactivates accounts.
- Closes only accounts whose balance is exactly zero.
- Retrieves account and customer information and transaction histories.
- Returns JSON responses and JSON HTTP errors.
- Protects PostgreSQL balance changes with transactions and row locking.
- Serves the API on loopback using `com.sun.net.httpserver`.

The system also includes a dependency-free executable test suite for the in-memory implementation and real HTTP smoke tests.

## Technology stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Build | Apache Maven |
| Database | PostgreSQL 14+ |
| Database access | JDBC and PostgreSQL JDBC driver 42.7.15 |
| HTTP server | JDK `com.sun.net.httpserver` |
| JSON | Small standard-library JSON parser/writer |
| CSV | Standard-library RFC-4180-style CSV reader |
| Packaging | Maven Shade JAR |
| Testing | Dependency-free executable Java test classes |

No application framework or external JSON/HTTP library is required.

## Requirements

- JDK 21 or newer, including `javac`, `java`, and `jdk.httpserver`
- Apache Maven 3.9 or newer
- PostgreSQL 14 or newer
- A PostgreSQL database named `bankdb`, or an equivalent database selected through `BANK_DB_URL`
- A PostgreSQL user that can create tables and indexes and read/write application tables

Check the installed tools:

```powershell
java -version
javac -version
mvn -version
psql --version
```

## Quick start

### 1. Create the database

Using `psql`:

```sql
CREATE DATABASE bankdb;
```

Using pgAdmin: create a database with the name `bankdb`.

### 2. Configure PostgreSQL credentials

Windows PowerShell:

```powershell
$env:BANK_DB_URL = "jdbc:postgresql://localhost:5432/bankdb"
$env:BANK_DB_USER = "postgres"
$env:BANK_DB_PASSWORD = "your-local-postgres-password"
$env:BANK_PORT = "8080"
```

Linux/macOS shell:

```bash
export BANK_DB_URL='jdbc:postgresql://localhost:5432/bankdb'
export BANK_DB_USER='postgres'
export BANK_DB_PASSWORD='your-local-postgres-password'
export BANK_PORT='8080'
```

### 3. Build and start

Windows:

```powershell
scripts\run.bat
```

Linux/macOS:

```bash
./scripts/run.sh
```

Or use Maven directly:

```bash
mvn clean package
java --add-modules jdk.httpserver -jar target/banking-management-system-2.0.1.jar
```

The server listens on `127.0.0.1`, so it is accessible locally through `http://localhost:8080` but is not exposed as a LAN or public interface.

### 4. Verify startup

```text
GET http://localhost:8080/health
```

Expected status: `200`.

```json
{
  "status": "UP",
  "service": "banking-management-system"
}
```

## Database setup

### Automatic schema initialization

`com.bankapp.repository.Database.initializeSchema()` reads `resources/db/schema.sql` on startup and executes each SQL statement.

Initialization:

- Creates `customers` if missing.
- Creates `bank_accounts` if missing.
- Creates `transactions` if missing.
- Creates indexes if missing.
- Never drops an existing table.
- Never deletes existing rows.
- Never overwrites existing customer IDs because seed insertion uses `ON CONFLICT DO NOTHING`.

The application therefore initializes a fresh database automatically, but schema evolution or migration is not managed by a migration framework.

### Tables

#### `customers`

| Column | PostgreSQL type | Constraints |
|---|---|---|
| `customer_id` | `VARCHAR(64)` | Primary key |
| `name` | `VARCHAR(100)` | Not null |
| `surname` | `VARCHAR(100)` | Not null |
| `father_name` | `VARCHAR(100)` | Not null, default `''` |
| `gender` | `VARCHAR(20)` | Not null, default `''` |
| `home_address` | `TEXT` | Not null, default `''` |
| `phone_number` | `VARCHAR(30)` | Not null, default `''` |
| `email` | `VARCHAR(150)` | Not null, default `''` |
| `date_of_birth` | `DATE` | Nullable |

#### `bank_accounts`

| Column | PostgreSQL type | Constraints |
|---|---|---|
| `account_number` | `VARCHAR(64)` | Primary key |
| `customer_id` | `VARCHAR(64)` | Foreign key to `customers.customer_id` |
| `account_type` | `VARCHAR(30)` | `SAVINGS` or `CURRENT` |
| `balance` | `NUMERIC(19,4)` | Not null, default `0`, cannot be negative |
| `currency` | `CHAR(3)` | Three uppercase letters |
| `status` | `VARCHAR(20)` | `ACTIVE`, `BLOCKED`, or `CLOSED` |
| `created_at` | `TIMESTAMP` | Not null |

`bank_accounts` has indexes on `customer_id`.

#### `transactions`

| Column | PostgreSQL type | Constraints |
|---|---|---|
| `transaction_id` | `VARCHAR(36)` | Primary key |
| `account_number` | `VARCHAR(64)` | Foreign key to `bank_accounts.account_number` |
| `transaction_type` | `VARCHAR(32)` | Not null |
| `amount` | `NUMERIC(19,4)` | Positive |
| `occurred_at` | `TIMESTAMP` | Not null |
| `description` | `TEXT` | Not null, default `''` |

Transaction types used by the application:

- `DEPOSIT`
- `WITHDRAWAL`
- `TRANSFER_IN`
- `TRANSFER_OUT`

Indexes cover account numbers and timestamps.

### Manual schema execution

The schema file is at `resources/db/schema.sql`. It can also be executed directly:

```bash
psql -U postgres -d bankdb -f resources/db/schema.sql
```

## Configuration

| Variable | Required | Default | Purpose |
|---|---:|---|---|
| `BANK_DB_URL` | No | `jdbc:postgresql://localhost:5432/bankdb` | PostgreSQL JDBC URL |
| `BANK_DB_USER` | Yes | None | PostgreSQL username |
| `BANK_DB_PASSWORD` | Yes | None | PostgreSQL password |
| `BANK_PORT` | No | `8080` | HTTP listening port |

The `.env.example` file documents the variables:

```text
BANK_DB_URL=jdbc:postgresql://localhost:5432/bankdb
BANK_DB_USER=postgres
BANK_DB_PASSWORD=replace-with-your-local-postgres-password
BANK_PORT=8080
```

This project does not automatically parse `.env`. In IntelliJ IDEA or a terminal, export or enter each variable explicitly.

For IntelliJ:

```text
BANK_DB_URL=jdbc:postgresql://localhost:5432/bankdb;BANK_DB_USER=postgres;BANK_DB_PASSWORD=your-password;BANK_PORT=8080
```

IntelliJ separates environment variables with semicolons.

Do not commit a real password. `.env` is ignored by Git.

### Currency behavior

New and existing accounts require a three-letter uppercase currency code, for example `AZN` or `USD`. The application:

- Uppercases currency values when constructing domain objects.
- Stores currency as `CHAR(3)`.
- Allows transfers only when source and destination currencies match.
- Does not perform exchange-rate conversion.

### Money precision

PostgreSQL stores monetary values with scale four:

```text
NUMERIC(19,4)
```

For account creation and balance-changing operations:

- Negative balances are rejected.
- Opening balances are normalized to exactly four decimal places.
- Transaction amounts must be positive.
- More than four decimal places are rejected instead of rounded.
- Exponents, decimals, and integer JSON numbers are accepted where valid.

Example valid values: `100`, `100.00`, `100.1234`.

Example invalid values: `-1`, `1.23456`, `0` for a deposit/withdrawal/transfer.

## Running the application

### Maven run

```bash
mvn clean package
java --add-modules jdk.httpserver -jar target/banking-management-system-2.0.1.jar
```

The Shade plugin creates `banking-management-system-2.0.1.jar` and sets `com.bankapp.Main` as the main class.

### Script run

Windows:

```powershell
scripts\run.bat
```

Linux/macOS:

```bash
./scripts/run.sh
```

The scripts change to the repository root, run `mvn clean package`, and execute the shaded JAR. Both scripts require the environment variables to be available to the shell or process that invokes them.

### IntelliJ run

1. Open or reload the Maven project.
2. Confirm JDK 21 is selected.
3. Create or edit an Application run configuration.
4. Set the main class to `com.bankapp.Main`.
5. Add PostgreSQL and optional port environment variables.
6. Run the configuration.

IntelliJ IDEA HTTP Client examples are available in `requests.http`.

### PostgreSQL connection check

The repository includes `com.bankapp.repository.DatabaseConnectionCheck`. Run it through IntelliJ or, after packaging, with the JAR:

```bash
java --add-modules jdk.httpserver -cp target/banking-management-system-2.0.1.jar com.bankapp.repository.DatabaseConnectionCheck
```

It prints `PostgreSQL connection successful!` and the database product name on success.

### Stop the application

Press `Ctrl+C` in the terminal. `com.bankapp.Main` also registers an HTTP-server shutdown hook.

## HTTP API

The base URL is:

```text
http://127.0.0.1:8080
```

If `BANK_PORT` is changed, use that port instead.

All data-changing bodies must use `application/json`. Request bodies are limited to 1 MiB. JSON responses use `Content-Type: application/json; charset=UTF-8`, and HTTP responses set `Cache-Control: no-store`.

### Routes

| Method | Route | Description | Success |
|---|---|---|---:|
| `GET` | `/health` | Service health check | `200` |
| `GET` | `/accounts` | List all accounts, ordered by account number | `200` |
| `POST` | `/accounts` | Create an account for an existing customer | `201` |
| `GET` | `/accounts/{accountNumber}` | Retrieve one account | `200` |
| `PUT` | `/accounts/{accountNumber}` | Set status to `ACTIVE` or `BLOCKED` | `200` |
| `DELETE` | `/accounts/{accountNumber}` | Close an account with a zero balance | `204` |
| `POST` | `/accounts/{accountNumber}/deposit` | Deposit funds | `200` |
| `POST` | `/accounts/{accountNumber}/withdraw` | Withdraw funds | `200` |
| `GET` | `/accounts/{accountNumber}/transactions` | Retrieve account transaction history | `200` |
| `GET` | `/customers/{customerId}` | Retrieve one customer | `200` |
| `GET` | `/customers/{customerId}/transactions` | Retrieve a customer's transaction history | `200` |
| `POST` | `/transfers` | Transfer funds between accounts | `200` |
| `OPTIONS` | any route | Returns allowed methods for routing contexts | `204` |

Unsupported methods return `405 Method Not Allowed` and an `Allow` response header.

Unknown routes return `404`:

```json
{
  "status": 404,
  "error": "Endpoint not found"
}
```

### HTTP status mapping

| Status | When returned |
|---:|---|
| `200` | Successful retrieval or balance/status operation |
| `201` | Account successfully created |
| `204` | Account closed or an empty `OPTIONS` response |
| `400` | Missing/invalid fields, invalid JSON, invalid status, currency mismatch, or invalid money precision |
| `404` | Account or customer not found; unknown route |
| `405` | HTTP method not supported by the route |
| `409` | Insufficient funds, duplicate resource, blocked/closed state, or database uniqueness conflict |
| `500` | Unexpected server or persistence failure |

Error bodies use:

```json
{
  "status": 400,
  "error": "A human-readable error message"
}
```

## Request and response examples

### Health check

Request:

```http
GET /health
```

### List accounts

Request:

```http
GET /accounts
```

Response:

```json
[
  {
    "accountNumber": "ACC-10001",
    "customerId": "CUST-0001",
    "accountType": "SAVINGS",
    "balance": 1000.0000,
    "currency": "AZN",
    "status": "ACTIVE",
    "createdAt": "2026-01-01T12:00:00"
  }
]
```

The exact `createdAt` timestamp is generated when the account is created.

### Create an account

```http
POST /accounts
Content-Type: application/json

{
  "accountNumber": "ACC-10002",
  "customerId": "CUST-0001",
  "accountType": "SAVINGS",
  "balance": 100,
  "currency": "AZN",
  "status": "ACTIVE"
}
```

Success: `201 Created`.

```json
{
  "accountNumber": "ACC-10002",
  "customerId": "CUST-0001",
  "accountType": "SAVINGS",
  "balance": 100.0000,
  "currency": "AZN",
  "status": "ACTIVE",
  "createdAt": "2026-01-01T12:05:00"
}
```

The `Location` response header is set to:

```text
/accounts/ACC-10002
```

Rules:

- `accountNumber`, `customerId`, `accountType`, `balance`, and `currency` are required.
- `status` is optional and defaults to `ACTIVE`.
- Only `ACTIVE` or `BLOCKED` is accepted for a new account.
- The customer must already exist.
- Account type must be `SAVINGS` or `CURRENT`.
- Duplicate account numbers return `409`.

### Get an account

```http
GET /accounts/ACC-10001
```

### Deposit

```http
POST /accounts/ACC-10001/deposit
Content-Type: application/json

{
  "amount": 50
}
```

The response is the updated account object. The operation:

- Locks the account row.
- Requires the account to exist.
- Requires `ACTIVE` status.
- Requires a positive amount with no more than four decimal places.
- Updates the balance and creates a `DEPOSIT` transaction in one database transaction.

### Withdraw

```http
POST /accounts/ACC-10001/withdraw
Content-Type: application/json

{
  "amount": 25
}
```

The response is the updated account object. The operation requires sufficient funds and `ACTIVE` status.

### Transfer

```http
POST /transfers
Content-Type: application/json

{
  "sourceAccountNumber": "ACC-10001",
  "destinationAccountNumber": "ACC-10002",
  "amount": 10
}
```

Success:

```json
{
  "message": "Transfer completed"
}
```

Rules:

- Source and destination account numbers must be different.
- Both accounts must exist.
- Both accounts must be `ACTIVE`.
- Both accounts must use the same currency.
- The source balance must cover the amount.
- The amount must be positive and have no more than four decimal places.

A failed transfer does not partially change either balance or create either transaction leg.

### Block or reactivate an account

```http
PUT /accounts/ACC-10002
Content-Type: application/json

{
  "status": "BLOCKED"
}
```

Only `ACTIVE` and `BLOCKED` are accepted. Blocked accounts cannot deposit, withdraw, or participate in transfers.

Reactivate:

```http
PUT /accounts/ACC-10002
Content-Type: application/json

{
  "status": "ACTIVE"
}
```

A closed account cannot be reactivated.

### Close an account

```http
DELETE /accounts/ACC-10002
```

Success: `204 No Content`.

Closing is allowed only when the account balance is exactly `0`. The account status becomes `CLOSED`. No closing transaction is created.

### Account transaction history

```http
GET /accounts/ACC-10001/transactions
```

Response:

```json
[
  {
    "transactionId": "4f3efeb2-0a89-4a7d-b5a9-4cd03d5c4b37",
    "accountNumber": "ACC-10001",
    "transactionType": "DEPOSIT",
    "amount": 50.0000,
    "timestamp": "2026-01-01T12:10:00",
    "description": "Money deposited"
  }
]
```

Rows are ordered by timestamp and transaction ID for account histories.

### Get a customer

```http
GET /customers/CUST-0001
```

Response:

```json
{
  "customerId": "CUST-0001",
  "name": "Alex",
  "surname": "Example",
  "fatherName": "Jordan",
  "gender": "OTHER",
  "homeAddress": "Sample address 1",
  "phoneNumber": "+0000000001",
  "email": "alex.example@example.invalid",
  "dateOfBirth": "1998-04-12"
}
```

### Customer transaction history

```http
GET /customers/CUST-0001/transactions
```

This route returns transactions across all accounts owned by the customer. Rows are ordered by timestamp and transaction ID.

### Ready-to-run examples

`requests.http` contains a complete sequence of IntelliJ HTTP Client requests:

- Health check
- Account listing and retrieval
- Customer retrieval
- Account creation
- Deposit
- Withdrawal
- Transfer
- Account and customer history
- Account blocking
- Account closing

## Data model

### `Customer`

An immutable customer object containing:

- Customer ID
- Name
- Surname
- Father name
- Gender
- Home address
- Phone number
- Email
- Date of birth

Name, surname, and customer ID are required; other textual fields may default to empty strings.

### `BankAccount`

A mutable account object containing:

- Account number
- Customer ID
- Account type
- Balance
- Currency
- Status
- Creation timestamp

Account mutations are synchronized in the in-memory implementation. The application permits account types `SAVINGS` and `CURRENT` and statuses `ACTIVE`, `BLOCKED`, and `CLOSED`.

### `Transaction`

An immutable transaction record containing:

- Transaction ID
- Account number
- Transaction type
- Amount
- Timestamp
- Description

The PostgreSQL implementation generates a UUID for each transaction.

## Architecture

```text
HTTP clients
     |
     v
BankHttpServer
  - loopback listener
  - fixed 8-thread executor
  - route context
     |
     v
BankApiHandler
  - route dispatch
  - JSON parsing
  - HTTP status mapping
  - JSON response serialization
     |
     v
BankService interface
     |
     +-------------------------------+
     v                               v
JdbcBankService                   Bank
PostgreSQL implementation         in-memory implementation
     |                               |
     v                               v
JDBC repositories               concurrent maps
  - customers
  - accounts
  - transactions
     |
     v
PostgreSQL
```

The running application entry point creates `JdbcBankService`, so PostgreSQL is the source of truth. The in-memory `Bank` implementation remains for unit testing and HTTP smoke tests.

### Main packages

| Package | Responsibility |
|---|---|
| `com.bankapp.model` | Domain objects |
| `com.bankapp.service` | Service contract and implementations |
| `com.bankapp.repository` | Database connection, schema, and JDBC persistence |
| `com.bankapp.http` | HTTP server, routing, JSON mapping |
| `com.bankapp.exception` | Domain and persistence exceptions |
| `com.bankapp.util` | Standard-library JSON and CSV utilities |

## Persistence and transaction behavior

### JDBC transactions

Deposits, withdrawals, status changes, account closure, account creation, and transfers use explicit JDBC transactions.

The transaction pattern:

1. Open a PostgreSQL connection.
2. Disable auto-commit.
3. Execute the operation.
4. Commit on success.
5. Roll back on SQL or runtime exceptions.
6. Close the connection and statement resources.

### Row locking

Balance-changing operations use `SELECT ... FOR UPDATE` on account rows.

For transfers:

1. Both account identifiers are checked.
2. Both account rows are locked.
3. Accounts are locked in ascending account-number order.
4. Account status and currency are checked.
5. Source funds are checked.
6. Both balances are updated.
7. Both transaction legs are inserted.
8. The transaction commits only if every step succeeds.

The deterministic lock order avoids opposite-direction lock-order deadlocks.

### Rollback behavior

When a transfer fails:

- No destination balance is changed.
- No source balance is changed.
- No `TRANSFER_IN` transaction is inserted.
- No `TRANSFER_OUT` transaction is inserted.

SQL uniqueness conflicts are translated to `409`; other SQL failures are wrapped as persistence failures and normally return `500`.

### Concurrency

The HTTP server uses a fixed pool of eight worker threads. PostgreSQL row locks serialize competing modifications to the same account. The in-memory implementation uses concurrent maps and synchronized account state for test isolation.

## Seed data

Startup loads `resources/data/customers.csv`.

The bundled demo file contains four synthetic customers:

| Customer ID | Name |
|---|---|
| `CUST-0001` | Alex Example |
| `CUST-0002` | Sam Sample |
| `CUST-0003` | Jamie Demo |
| `CUST-0004` | Casey Test |

Seed customers are inserted only if their customer IDs do not already exist.

After seeding:

- If the account table is empty, the application creates `ACC-10001`.
- The demo account belongs to `CUST-0001`.
- It is a `SAVINGS` account.
- It uses `AZN`.
- It starts with `1000.00`.
- It has status `ACTIVE`.

The demo account is not recreated if the account table already contains data.

The names and contact details are synthetic and use `.invalid` email addresses.

## Testing

The repository contains two executable test classes:

- `BankServiceTest`: in-memory service behavior and concurrency
- `BankApiSmokeTest`: live HTTP server behavior on an ephemeral port
- `AllTests`: runs both test groups

The tests do not require a running PostgreSQL database.

### Windows

```powershell
scripts\test.bat
```

### Linux/macOS

```bash
./scripts/test.sh
```

The scripts compile all `src/**/*.java` files, copy resources to `.test-build/main`, compile all `test/**/*.java` files, and run:

```text
com.bankapp.AllTests
```

The scripts remove `.test-build` on completion. On failure, the scripts stop before the cleanup step.

The test suite covers:

- Bundled customer CSV loading
- Quoted CSV fields and escaped quotes
- Deposit and withdrawal behavior
- Insufficient funds
- Duplicate accounts
- Successful and failed transfers
- Blocked and closed accounts
- Concurrent withdrawals
- Opposite-direction concurrent transfers
- HTTP health and account routes
- Account creation
- Transfer route behavior
- Transaction history
- JSON and method-error responses
- Blocking and closing via HTTP

It is not a JUnit suite and does not require a test framework dependency.

## Project structure

```text
BankingManagementSystem/
├── pom.xml
├── README.md
├── requests.http
├── .env.example
├── .gitignore
├── bank_accounts.csv
├── customers.csv
├── transactions.csv
├── resources/
│   ├── data/
│   │   └── customers.csv
│   └── db/
│       └── schema.sql
├── scripts/
│   ├── run.bat
│   ├── run.sh
│   ├── test.bat
│   └── test.sh
├── src/
│   └── com/bankapp/
│       ├── Main.java
│       ├── exception/
│       │   ├── AccountNotFoundException.java
│       │   ├── CustomerNotFoundException.java
│       │   ├── InsufficientFundsException.java
│       │   ├── PersistenceException.java
│       │   └── ResourceConflictException.java
│       ├── http/
│       │   ├── ApiJson.java
│       │   ├── BankApiHandler.java
│       │   └── BankHttpServer.java
│       ├── model/
│       │   ├── BankAccount.java
│       │   ├── Customer.java
│       │   └── Transaction.java
│       ├── repository/
│       │   ├── BankAccountJdbcRepository.java
│       │   ├── CustomerJdbcRepository.java
│       │   ├── CustomerRepository.java
│       │   ├── Database.java
│       │   ├── DatabaseConnectionCheck.java
│       │   └── TransactionJdbcRepository.java
│       ├── service/
│       │   ├── Bank.java
│       │   ├── BankService.java
│       │   └── JdbcBankService.java
│       └── util/
│           ├── CsvReader.java
│           └── Json.java
├── test/
│   └── com/bankapp/
│       ├── AllTests.java
│       ├── BankApiSmokeTest.java
│       └── BankServiceTest.java
└── target/
    └── banking-management-system-2.0.1.jar
```

The root-level `bank_accounts.csv`, `customers.csv`, and `transactions.csv` files are legacy/inspectable data files. The running application loads customer seed data from `resources/data/customers.csv` and stores operational data in PostgreSQL.

`target/` and `.test-build/` are generated directories and should not be edited manually.

## Using IntelliJ IDEA

### Maven project setup

1. Open the repository directory.
2. Reload the Maven project.
3. Confirm JDK 21 is used for the project SDK and language level.
4. Confirm Maven has downloaded PostgreSQL JDBC dependencies.

### Environment variables

Set variables in **Run > Edit Configurations** for `com.bankapp.Main`.

Use semicolon-separated `NAME=value` entries:

```text
BANK_DB_URL=jdbc:postgresql://localhost:5432/bankdb;BANK_DB_USER=postgres;BANK_DB_PASSWORD=your-password;BANK_PORT=8080
```

### HTTP Client

Open `requests.http`, choose an environment or use the default URL, and run individual requests from the editor gutter.

### Database tool window

In IntelliJ IDEA, create a PostgreSQL data source for `localhost:5432/bankdb` if desired. The application itself does not require the IDE database plugin.

## Troubleshooting

### `BANK_DB_USER environment variable is not configured`

Set `BANK_DB_USER` and restart the application.

### `BANK_DB_PASSWORD environment variable is not configured`

Set `BANK_DB_PASSWORD` and restart the application. The password is read from the environment; it is not prompted or read from `.env` automatically.

### `Could not initialize PostgreSQL schema`

Check that:

- PostgreSQL is running.
- The database specified by `BANK_DB_URL` exists.
- The host, port, database name, username, and password are correct.
- The PostgreSQL user can create tables and indexes.
- PostgreSQL accepts TCP connections on the configured host.

### `Connection refused`

Verify that PostgreSQL is running and listening on the configured port, normally `5432`.

### `Password authentication failed`

Set the correct password in `BANK_DB_PASSWORD`. IntelliJ users should add it to the run configuration rather than only to a shell.

### `No customers are available`

Startup loads `resources/data/customers.csv` and inserts it. Verify `resources/data/customers.csv` is packaged and readable and contains valid rows.

### Port already in use

Set a different valid port:

```powershell
$env:BANK_PORT = "8081"
```

Valid ports are `0` through `65535` in the server constructor. `0` selects an ephemeral port and is primarily used by tests; normal interactive startup should use a fixed port such as `8080`.

### Account creation returns `Customer not found`

Create the account only for an existing customer ID. The bundled IDs are `CUST-0001` through `CUST-0004`.

### Transfer fails with `Account currencies do not match`

Source and destination accounts must use the same uppercase three-letter currency code.

### Account cannot close

Withdraw or transfer the entire balance until it equals exactly `0.0000`, then retry `DELETE`.

### Test script fails

Run it from the repository through the script rather than from an unrelated directory:

```powershell
scripts\test.bat
```

```bash
./scripts/test.sh
```

Check that JDK 21 is active and `javac` is available on `PATH`.

## Security and production gaps

Before deploying this project as a real service, add and design:

- Authentication and authorization
- Password/API-key secret storage
- HTTPS/TLS termination or reverse-proxy TLS
- CORS policy where browser clients are intended
- Request size and timeout policy
- Rate limiting and abuse detection
- Idempotency keys for deposits, withdrawals, and transfers
- Audit logs for administrative and financial actions
- Immutable ledger semantics and reconciliation
- Database migration/versioning tooling
- Connection pooling
- Database SSL configuration
- Structured logging and metrics
- Health, readiness, and liveness probes
- Retry, circuit-breaker, and transaction timeout policy
- Input and output schemas shared with API clients
- API versioning
- Backups and disaster recovery
- Stronger account and transaction identifier validation
- Real deployment firewall and network policy
- Security testing and threat modeling
- Fraud controls and regulatory controls

The HTTP service is intentionally a local educational server. It has no authentication or authorization boundary. Do not expose it directly to untrusted networks or use it with real customer or financial data.
