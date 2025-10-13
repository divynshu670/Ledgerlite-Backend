-- V1__init.sql for account-service

CREATE TABLE accounts (
                          id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                          name text NOT NULL,
                          balance numeric(20,2) NOT NULL DEFAULT 0,
                          created_at timestamptz NOT NULL DEFAULT now(),
                          version bigint NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_accounts_name ON accounts (lower(name));

CREATE TABLE idempotency_keys (
                                  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                                  idempotency_key text UNIQUE NOT NULL,
                                  created_at timestamptz NOT NULL DEFAULT now()
);
