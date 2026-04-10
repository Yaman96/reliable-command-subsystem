# Reliable Command Subsystem

Multi-module library: **task queue** (async jobs with retries, DLQ, PostgreSQL `SKIP LOCKED`) and **transactional outbox** (relay to Kafka + Rabbit).

## Modules

| Module | Role |
|--------|------|
| `subsystem-bom` | Internal BOM (versions) |
| `subsystem-core` | Shared types, backoff, payload storage/upcaster SPI |
| `task-queue-core` / `task-queue-jpa` | Task queue API + JPA + worker |
| `task-queue-spring-boot-starter` | Auto-config, scheduling, Actuator health |
| `outbox-core` / `outbox-jpa` | Outbox API + JPA + relay |
| `outbox-bridge-kafka` / `outbox-bridge-rabbit` | Broker publishers |
| `outbox-spring-boot-starter` | Composite publisher, relay scheduler, health |
| `subsystem-testkit` | PostgreSQL Testcontainers JUnit extension |
| `subsystem-docs` | Runbook + reference DDL |

## Build

```bash
cd reliable-command-subsystem && mvn verify
```

## Consumer apps

Add starters and configure `app.commands.*` (see [subsystem-docs/README.md](subsystem-docs/README.md)).

Provide `KafkaTemplate` and/or `RabbitTemplate` when using `outbox-spring-boot-starter`.

Register `TaskJobHandler` beans for each job `type`.
