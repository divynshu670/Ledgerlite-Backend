-- V1__init.sql for transaction-service

CREATE TABLE transactions (
                              id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                              idempotency_key varchar(255) UNIQUE,
                              from_account uuid NOT NULL,
                              to_account uuid NOT NULL,
                              amount numeric(20,2) NOT NULL,
                              status varchar(20) NOT NULL,
                              created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_tx_from_account ON transactions(from_account);
CREATE INDEX IF NOT EXISTS idx_tx_to_account ON transactions(to_account);

-- Outbox table for transactional-outbox pattern
CREATE TABLE outbox (
                        id bigserial PRIMARY KEY,
                        aggregate_type varchar(100),
                        aggregate_id uuid,
                        type varchar(100),
                        payload jsonb,
                        published boolean DEFAULT FALSE,
                        created_at timestamptz DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_outbox_published ON outbox(published);
