-- Add saga_state column to track distributed transaction progress
ALTER TABLE transactions 
ADD COLUMN IF NOT EXISTS saga_state VARCHAR(20) DEFAULT 'PENDING';

-- Add index for querying by saga state
CREATE INDEX IF NOT EXISTS idx_transactions_saga_state 
ON transactions(saga_state);

-- Add last_updated timestamp for tracking state changes
ALTER TABLE transactions 
ADD COLUMN IF NOT EXISTS last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP;

-- Add compensation details column for storing compensation information
ALTER TABLE transactions 
ADD COLUMN IF NOT EXISTS compensation_details TEXT;

-- Update existing rows to have PENDING or COMPLETED saga state based on status
UPDATE transactions 
SET saga_state = CASE 
    WHEN status = 'SUCCESS' THEN 'COMPLETED'
    WHEN status = 'FAILED' THEN 'FAILED'
    ELSE 'PENDING'
END
WHERE saga_state IS NULL OR saga_state = 'PENDING';
