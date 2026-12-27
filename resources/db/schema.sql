CREATE TABLE IF NOT EXISTS customers (
    customer_id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    surname VARCHAR(100) NOT NULL,
    father_name VARCHAR(100) NOT NULL DEFAULT '',
    gender VARCHAR(20) NOT NULL DEFAULT '',
    home_address TEXT NOT NULL DEFAULT '',
    phone_number VARCHAR(30) NOT NULL DEFAULT '',
    email VARCHAR(150) NOT NULL DEFAULT '',
    date_of_birth DATE
);

CREATE TABLE IF NOT EXISTS bank_accounts (
    account_number VARCHAR(64) PRIMARY KEY,
    customer_id VARCHAR(64) NOT NULL,
    account_type VARCHAR(30) NOT NULL,
    balance NUMERIC(19,4) NOT NULL DEFAULT 0,
    currency CHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_account_customer
        FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    CONSTRAINT chk_account_balance CHECK (balance >= 0),
    CONSTRAINT chk_account_type CHECK (account_type IN ('SAVINGS', 'CURRENT')),
    CONSTRAINT chk_account_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_account_status CHECK (status IN ('ACTIVE', 'BLOCKED', 'CLOSED'))
);

CREATE TABLE IF NOT EXISTS transactions (
    transaction_id VARCHAR(36) PRIMARY KEY,
    account_number VARCHAR(64) NOT NULL,
    transaction_type VARCHAR(32) NOT NULL,
    amount NUMERIC(19,4) NOT NULL,
    occurred_at TIMESTAMP NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    CONSTRAINT fk_transaction_account
        FOREIGN KEY (account_number) REFERENCES bank_accounts(account_number),
    CONSTRAINT chk_transaction_amount CHECK (amount > 0)
);

CREATE INDEX IF NOT EXISTS idx_accounts_customer ON bank_accounts(customer_id);
CREATE INDEX IF NOT EXISTS idx_transactions_account ON transactions(account_number);
CREATE INDEX IF NOT EXISTS idx_transactions_occurred_at ON transactions(occurred_at);
