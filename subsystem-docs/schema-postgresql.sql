-- Optional reference DDL (Hibernate ddl-auto=update also works for dev)
-- Adjust schema names / indexes for production governance (Liquibase/Flyway recommended).

CREATE TABLE IF NOT EXISTS subsystem_task_job (
    id BIGSERIAL PRIMARY KEY,
    queue_name VARCHAR(128) NOT NULL,
    tenant_key VARCHAR(128) NOT NULL DEFAULT '',
    partition_key VARCHAR(256),
    idempotency_key VARCHAR(256),
    type VARCHAR(256) NOT NULL,
    status VARCHAR(32) NOT NULL,
    schema_version INT NOT NULL,
    payload_inline BYTEA,
    payload_ref VARCHAR(512),
    priority INT NOT NULL DEFAULT 0,
    deadline_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    trace_id VARCHAR(64),
    correlation_id VARCHAR(128),
    causation_id VARCHAR(128),
    attempt INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL,
    next_run_at TIMESTAMPTZ NOT NULL,
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_task_job_idempotency
    ON subsystem_task_job (queue_name, tenant_key, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS subsystem_outbox_event (
    id BIGSERIAL PRIMARY KEY,
    tenant_key VARCHAR(128) NOT NULL DEFAULT '',
    aggregate_type VARCHAR(256),
    aggregate_id VARCHAR(256),
    event_type VARCHAR(256) NOT NULL,
    partition_key VARCHAR(256),
    idempotency_key VARCHAR(256),
    status VARCHAR(32) NOT NULL,
    schema_version INT NOT NULL,
    payload_inline BYTEA,
    payload_ref VARCHAR(512),
    headers_json TEXT,
    deadline_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    trace_id VARCHAR(64),
    correlation_id VARCHAR(128),
    causation_id VARCHAR(128),
    attempt INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL,
    next_run_at TIMESTAMPTZ NOT NULL,
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_outbox_idempotency
    ON subsystem_outbox_event (tenant_key, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
