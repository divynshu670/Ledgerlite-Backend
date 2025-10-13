-- V1__reconciliation.sql
-- Reconciliation service schema for nightly / ad-hoc runs and results
-- Place at: backend/reconciliation-service/src/main/resources/db/migration/V1__reconciliation.sql

-- enable pgcrypto for gen_random_uuid() (safe if extension already exists)
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- reconciliation_runs: one row per reconciliation job execution
CREATE TABLE IF NOT EXISTS reconciliation_runs (
                                                   id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    run_name text,
    started_at timestamptz NOT NULL DEFAULT now(),
    finished_at timestamptz,
    status varchar(32) NOT NULL, -- PENDING, RUNNING, SUCCESS, PARTIAL, FAILED
    details jsonb DEFAULT '{}'::jsonb
    );

CREATE INDEX IF NOT EXISTS idx_recon_runs_status ON reconciliation_runs(status);
CREATE INDEX IF NOT EXISTS idx_recon_runs_started_at ON reconciliation_runs(started_at);

-- reconciliation_items: expected vs actual per item checked
CREATE TABLE IF NOT EXISTS reconciliation_items (
                                                    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    run_id uuid NOT NULL REFERENCES reconciliation_runs(id) ON DELETE CASCADE,
    source text NOT NULL,           -- e.g. 'transactions', 'ledger_entries', 'external_bank'
    source_id uuid,                 -- id in source system (e.g. transaction id) - nullable for external rows
    expected_amount numeric(20,2),
    actual_amount numeric(20,2),
    reconciled boolean DEFAULT FALSE,
    severity varchar(16) DEFAULT 'MEDIUM', -- e.g. LOW / MEDIUM / HIGH
    reason text,
    metadata jsonb DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
    );

CREATE INDEX IF NOT EXISTS idx_recon_items_runid ON reconciliation_items(run_id);
CREATE INDEX IF NOT EXISTS idx_recon_items_source ON reconciliation_items(source);
CREATE INDEX IF NOT EXISTS idx_recon_items_reconciled ON reconciliation_items(reconciled);

-- reconciliation_summary: aggregated results for quick reporting
CREATE TABLE IF NOT EXISTS reconciliation_summary (
                                                      id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    run_id uuid NOT NULL REFERENCES reconciliation_runs(id) ON DELETE CASCADE,
    total_items integer NOT NULL DEFAULT 0,
    mismatches integer NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now()
    );

CREATE INDEX IF NOT EXISTS idx_recon_summary_runid ON reconciliation_summary(run_id);

-- reconciliation_schedules: optional persisted schedules for cron-driven runs
CREATE TABLE IF NOT EXISTS reconciliation_schedules (
                                                        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name text NOT NULL,
    cron_expression text NOT NULL,
    enabled boolean DEFAULT true,
    last_run timestamptz
    );

CREATE UNIQUE INDEX IF NOT EXISTS ux_recon_schedule_name ON reconciliation_schedules(lower(name));

