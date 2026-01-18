-- Performance Indices for Transaction Service
-- Add these indices to improve query performance

-- Index on idempotency_key for fast lookup during idempotent operations
CREATE INDEX IF NOT EXISTS idx_transactions_idempotency_key 
ON transactions(idempotency_key) 
WHERE idempotency_key IS NOT NULL;

-- Index on status for filtering by transaction status
CREATE INDEX IF NOT EXISTS idx_transactions_status 
ON transactions(status);

-- Index on created_at for time-based queries (DESC for recent first)
CREATE INDEX IF NOT EXISTS idx_transactions_created_at 
ON transactions(created_at DESC);

-- Composite index for common query patterns (from account + time range)
CREATE INDEX IF NOT EXISTS idx_transactions_from_account_created 
ON transactions(from_account, created_at DESC);

-- Composite index for to account queries
CREATE INDEX IF NOT EXISTS idx_transactions_to_account_created 
ON transactions(to_account, created_at DESC);

-- Outbox table indices for efficient polling
CREATE INDEX IF NOT EXISTS idx_outbox_published_id 
ON outbox(published, id) 
WHERE NOT published;

-- Index for outbox cleanup queries
CREATE INDEX IF NOT EXISTS idx_outbox_created_at 
ON outbox(created_at) 
WHERE published = true;
