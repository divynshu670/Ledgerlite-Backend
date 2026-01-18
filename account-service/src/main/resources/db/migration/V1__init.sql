-- V1__init.sql for account-service

CREATE TABLE accounts (
                          id uuid PRIMARY KEY,
                          owner_name text NOT NULL,
                          balance numeric(20,2) NOT NULL DEFAULT 0,
                          currency varchar(10) NOT NULL DEFAULT 'INR',
                          created_at timestamptz NOT NULL DEFAULT now(),
                          status varchar(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX IF NOT EXISTS idx_accounts_owner ON accounts (owner_name);

CREATE TABLE account_updates (
                                 id uuid PRIMARY KEY,
                                 account_id uuid NOT NULL REFERENCES accounts(id),
                                 transaction_id uuid UNIQUE NOT NULL,
                                 amount numeric(20,2) NOT NULL,
                                 type varchar(10) NOT NULL,
                                 created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_account_updates_account ON account_updates(account_id);
CREATE INDEX IF NOT EXISTS idx_account_updates_transaction ON account_updates(transaction_id);
