-- Performance Indices for Ledger Service
-- Add these indices to improve query performance

-- Index on created_at for time-based queries (already exists in entity, verifying)
CREATE INDEX IF NOT EXISTS idx_ledger_created_at 
ON ledger_entries(created_at DESC);

-- Composite index for account queries with time range
CREATE INDEX IF NOT EXISTS idx_ledger_account_time 
ON ledger_entries(account_id, created_at DESC);

-- Index on transaction_id for fetching all entries of a transaction
CREATE INDEX IF NOT EXISTS idx_ledger_transaction_id 
ON ledger_entries(transaction_id);

-- Index on type for filtering by entry type
CREATE INDEX IF NOT EXISTS idx_ledger_type 
ON ledger_entries(type);

-- Composite index for account balance calculations (account + type + time)
CREATE INDEX IF NOT EXISTS idx_ledger_balance_calc 
ON ledger_entries(account_id, type, created_at);

-- Composite index for transaction validation queries
CREATE INDEX IF NOT EXISTS idx_ledger_tx_account_type 
ON ledger_entries(transaction_id, account_id, type);
