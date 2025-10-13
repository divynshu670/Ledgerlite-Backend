-- V1__auth.sql (Auth service schema)
-- Requires pgcrypto extension for gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Users table
CREATE TABLE users (
                       id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                       username text NOT NULL,
                       email text,
                       password_hash text, -- bcrypt/argon hashed password
                       enabled boolean NOT NULL DEFAULT true,
                       locked boolean NOT NULL DEFAULT false,
                       created_at timestamptz NOT NULL DEFAULT now(),
                       last_login timestamptz,
                       metadata jsonb DEFAULT '{}'::jsonb
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_username ON users(lower(username));
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email ON users(lower(email));

-- Roles / authorities
CREATE TABLE roles (
                       id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                       name text NOT NULL UNIQUE,
                       description text
);

CREATE TABLE user_roles (
                            user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            role_id uuid NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
                            PRIMARY KEY(user_id, role_id)
);

-- OTP (one-time password) table (for login/2FA)
CREATE TABLE otp_codes (
                           id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                           user_id uuid REFERENCES users(id) ON DELETE CASCADE,
                           code varchar(10) NOT NULL,
                           type varchar(30) NOT NULL, -- example: 'LOGIN', 'PASSWORD_RESET'
                           expires_at timestamptz NOT NULL,
                           consumed boolean DEFAULT FALSE,
                           created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_otp_user ON otp_codes(user_id);
CREATE INDEX IF NOT EXISTS idx_otp_expires ON otp_codes(expires_at);

-- Refresh tokens (if you persist them)
CREATE TABLE refresh_tokens (
                                id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                                user_id uuid REFERENCES users(id) ON DELETE CASCADE,
                                token_hash text NOT NULL, -- store hash of token for safety
                                issued_at timestamptz NOT NULL DEFAULT now(),
                                expires_at timestamptz NOT NULL,
                                revoked boolean DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_refresh_user ON refresh_tokens(user_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_refresh_tokenhash ON refresh_tokens(token_hash);

-- OAuth clients (optional, for in-service client registration)
CREATE TABLE oauth_clients (
                               id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                               client_id text NOT NULL UNIQUE,
                               client_secret_hash text,
                               redirect_uris text[],
                               scopes text[],
                               grant_types text[],
                               public_client boolean DEFAULT false,
                               created_at timestamptz NOT NULL DEFAULT now(),
                               metadata jsonb DEFAULT '{}'::jsonb
);

-- Audit log for auth events (login, password reset, token issuance)
CREATE TABLE auth_audit (
                            id bigserial PRIMARY KEY,
                            user_id uuid,
                            event_type text NOT NULL,
                            details jsonb,
                            created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_auth_audit_user ON auth_audit(user_id);

