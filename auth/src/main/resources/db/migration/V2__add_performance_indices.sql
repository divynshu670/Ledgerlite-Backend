-- Performance Indices for Auth Service
-- Add these indices to improve query performance

-- Users table
-- Index on email for login queries (likely already unique, but explicit index helps)
CREATE INDEX IF NOT EXISTS idx_users_email 
ON users(email);

-- Index on created_at for user registration analytics
CREATE INDEX IF NOT EXISTS idx_users_created_at 
ON users(created_at DESC);

-- Refresh Tokens table
-- Index on user_id for finding user's tokens
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id 
ON refresh_tokens(user_id);

-- Index for cleanup of expired tokens
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires_at 
ON refresh_tokens(expires_at) 
WHERE NOT revoked;

-- Composite index for token validation
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_validation 
ON refresh_tokens(user_id, revoked, expires_at);

-- OTPs table
-- Index on user_id for user's OTP history
CREATE INDEX IF NOT EXISTS idx_otps_user_id 
ON otps(user_id) 
WHERE user_id IS NOT NULL;

-- Index for cleanup of expired OTPs
CREATE INDEX IF NOT EXISTS idx_otps_expires_at 
ON otps(expires_at);

-- Composite index for OTP validation
CREATE INDEX IF NOT EXISTS idx_otps_validation 
ON otps(id, consumed, expires_at);

-- Index on purpose for analytics
CREATE INDEX IF NOT EXISTS idx_otps_purpose 
ON otps(purpose);
