-- Performance Indices for Account Service
-- Add these indices to improve query performance

-- Index on account status for filtering active accounts
CREATE INDEX IF NOT EXISTS idx_accounts_status 
ON accounts(status);

-- Index on created_at for time-based queries
CREATE INDEX IF NOT EXISTS idx_accounts_created_at 
ON accounts(created_at DESC);

-- Index on owner_name for search functionality
CREATE INDEX IF NOT EXISTS idx_accounts_owner_name 
ON accounts(owner_name);

-- Account Updates table indices
-- Index on account_id for fetching update history
CREATE INDEX IF NOT EXISTS idx_account_updates_account_id 
ON account_updates(account_id, created_at DESC);

-- Index on transaction_id for idempotency checks (already has unique constraint, but explicit index helps)
CREATE INDEX IF NOT EXISTS idx_account_updates_transaction_id 
ON account_updates(transaction_id);

-- Index on type for filtering by update type
CREATE INDEX IF NOT EXISTS idx_account_updates_type 
ON account_updates(type);

-- Composite index for audit queries (account + time range)
CREATE INDEX IF NOT EXISTS idx_account_updates_audit 
ON account_updates(account_id, type, created_at DESC);
