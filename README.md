# Banking Management System

A Core Java banking backend built as a learning project. It uses the Java built-in HTTP server, a small JSON reader/writer, and concurrent in-memory storage.

> This is an educational project, not a production banking platform. It does not implement authentication, authorization, TLS termination, fraud controls, regulated audit requirements, or production-grade operational safeguards.

## Requirements

- JDK 21 or later
- Apache Maven 3.9 or later for packaging

The source is written for Java 21 and should also run on later JDKs.

## Run

```bash
mvn clean package
java --add-modules jdk.httpserver -jar target/banking-management-system-2.0.1.jar
```

The application loads the synthetic customers bundled in `resources/data/customers.csv`, creates a starter account (`ACC-10001`) for `CUST-0001`, and starts the HTTP server on port `8080`.

Change the port with the `BANK_PORT` environment variable.

On Windows PowerShell:

```powershell
$env:BANK_PORT = "8081"
java --add-modules jdk.httpserver -jar target/banking-management-system-2.0.1.jar
```

On Linux/macOS:

```bash
BANK_PORT=8081 java --add-modules jdk.httpserver -jar target/banking-management-system-2.0.1.jar
```

The in-memory data is lost when the application stops.

## API endpoints

Base URL: `http://localhost:8080`

| Method | Endpoint | Description | Success |
|---|---|---|---:|
| GET | `/health` | Server health check | 200 |
| GET | `/accounts` | List accounts | 200 |
| POST | `/accounts` | Create an account | 201 |
| GET | `/accounts/{accountNumber}` | Get account details | 200 |
| PUT | `/accounts/{accountNumber}` | Change status to `ACTIVE` or `BLOCKED` | 200 |
| DELETE | `/accounts/{accountNumber}` | Close an account with zero balance | 204 |
| POST | `/accounts/{accountNumber}/deposit` | Deposit money | 200 |
| POST | `/accounts/{accountNumber}/withdraw` | Withdraw money | 200 |
| GET | `/accounts/{accountNumber}/transactions` | List account transactions | 200 |
| GET | `/customers/{customerId}` | Get customer details | 200 |
| GET | `/customers/{customerId}/transactions` | List customer transactions | 200 |
| POST | `/transfers` | Transfer money between accounts | 200 |

Example create-account request:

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

Example transfer request:

```http
POST /transfers
Content-Type: application/json

{
  "sourceAccountNumber": "ACC-10001",
  "destinationAccountNumber": "ACC-10002",
  "amount": 10
}
```

`requests.http` contains ready-to-run examples for IntelliJ IDEA HTTP Client or another compatible editor.

## Error responses

The API returns JSON error objects with a status code:

```json
{
  "status": 404,
  "error": "Account not found: ACC-UNKNOWN"
}
```

Implemented status codes include 400 (invalid input/JSON), 404 (unknown customer/account/route), 405 (unsupported method), 409 (business conflict such as duplicate account, blocked account, or insufficient funds), and 500 (unexpected internal failure).

## Project layout

```text
BankingManagementSystem/
├── pom.xml
├── README.md
├── requests.http
├── .env.example
├── scripts/
│   ├── run.sh
│   ├── run.bat
│   ├── test.sh
│   └── test.bat
├── resources/
│   └── data/customers.csv
├── src/com/bankapp/
│   ├── Main.java
│   ├── exception/
│   ├── http/
│   │   ├── ApiJson.java
│   │   ├── BankApiHandler.java
│   │   └── BankHttpServer.java
│   ├── model/
│   ├── repository/
│   ├── service/
│   └── util/
└── test/com/bankapp/
```

The Java source folder intentionally remains `src/com/bankapp`, matching the layout of the project you uploaded. The complete HTTP implementation is in `src/com/bankapp/http/`.

## Test

The repository includes dependency-free service and HTTP smoke tests.

Linux/macOS:

```bash
./scripts/test.sh
```

Windows:

```bat
scripts\test.bat
```

The test runner compiles the source with `javac` and exercises deposits, withdrawals, insufficient-funds handling, transfers, account status, concurrent withdrawals, and HTTP endpoints on an ephemeral local port.

## Design notes

- `BankService` defines the banking operations used by the HTTP layer.
- `Bank` is the in-memory implementation and uses `ConcurrentHashMap` plus synchronized account operations.
- `BankApiHandler` maps HTTP routes to service operations.
- `Json` handles the JSON subset used by this API without an additional compile-time library.
- `CustomerRepository` loads the bundled demonstration customers from the classpath.

## Security and production limitations

This project is intentionally an educational backend. Before any real deployment, add authentication and authorization, HTTPS, request rate limiting, robust audit trails, idempotency keys for money-moving requests, secrets management, monitoring, and a security review. Never load or publish real customer personal data in the demo CSV.
