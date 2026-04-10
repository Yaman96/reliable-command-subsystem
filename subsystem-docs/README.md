# Reliable Command Subsystem — documentation

## Task queue vs outbox

| Subsystem | Purpose | Delivery semantics |
|-----------|---------|-------------------|
| **Task queue** | Run application logic asynchronously with retries | At-least-once handler execution; idempotent handlers recommended |
| **Transactional outbox** | Publish domain events after the same DB commit as business data | At-least-once to broker; consumers must be idempotent |

## Spring Boot properties (`app.commands`)

### Task queue

- `app.commands.task-queue.enabled` (default `true`)
- `app.commands.task-queue.batch-size` (default `25`)
- `app.commands.task-queue.poll-interval-ms` (default `1000`)
- `app.commands.task-queue.max-inline-payload-bytes` (default `65536`)
- `app.commands.task-queue.worker-queue-filter` — optional; limit worker to one logical queue name
- `app.commands.task-queue.missing-transaction` — `PERSIST_IMMEDIATELY` | `FAIL` for `enqueueAfterCommit` without TX
- `app.commands.retry.mode` — `fixed` | `exponential` | `exponential_jitter`
- `app.commands.retry.base-delay`, `multiplier`, `max-delay`, `jitter-ratio`

### Outbox

- `app.commands.outbox.enabled` (default `true`)
- `app.commands.outbox.relay-batch-size`, `relay-poll-interval-ms`
- `app.commands.outbox.max-inline-payload-bytes`
- `app.commands.outbox.kafka.enabled`, `kafka.send-timeout-seconds`
- `app.commands.outbox.rabbit.enabled`, `rabbit.exchange`
- `app.commands.outbox.retry.mode`, `base-delay`, `multiplier`, `max-delay`, `jitter-ratio` (see `OutboxSubsystemProperties.Outbox.Retry`)

### Actuator health

- `management.health.task-queue.enabled=true` — `taskQueue` indicator (pending count, oldest `next_run_at`)
- `management.health.outbox.enabled=true` — `outbox` indicator

## Handlers

Register each `TaskJobHandler` as a Spring bean (`@Component` or `@Bean`). Optional classpath scanning can be implemented in the application using `ClassPathScanningCandidateComponentProvider` (see plan).

## PostgreSQL schema

See `schema-postgresql.sql` for DDL compatible with JPA entities (`subsystem_task_job`, `subsystem_outbox_event`).

## Runbook (lag / DLQ)

1. Check Actuator health components `taskQueue` and `outbox` for `pending` and `oldestPendingNextRun`.
2. Inspect metrics: `subsystem.task.queue.*`, `subsystem.outbox.*`.
3. For poison messages: rows in `DEAD_LETTER` status — use `TaskQueueClient.requeueFromDlq` / `OutboxClient.requeueFromDlq` after fixing root cause.
