
CREATE TABLE ledger_entries (
                                id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                                transaction_id uuid NOT NULL,
                                account_id uuid NOT NULL,
                                amount numeric(20,2) NOT NULL,
                                type varchar(10) NOT NULL, -- DEBIT or CREDIT
                                created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ledger_account ON ledger_entries(account_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_ledger_transaction_pair ON ledger_entries(transaction_id, account_id, type);
