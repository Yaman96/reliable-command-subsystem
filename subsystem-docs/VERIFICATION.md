# Verification strategy

## Unit tests (`subsystem-core`)

- **Backoff policies**: fixed / exponential growth (`BackoffPoliciesTest`).
- **Payload upcaster chain**: multi-step version migration (`PayloadUpcasterChainTest`).

## Slice / integration (recommended extensions)

- **`@DataJpaTest`** with PostgreSQL (Testcontainers): repository queries, unique idempotency constraints, state transitions.
- **SKIP LOCKED**: requires PostgreSQL (or compatible); not validated on H2 in default profile.
- **`subsystem-testkit`**: `PostgresTestcontainerExtension` sets `spring.datasource.*` for JUnit 5.

## Spring Boot integration

- **Task queue**: `@SpringBootTest` with `task-queue-spring-boot-starter`, mock handlers, assert `TaskQueueClient.enqueue` + worker processing.
- **Outbox**: same with `outbox-spring-boot-starter`, `Testcontainers` Kafka + Rabbit, assert relay + consumer receives message.

## Broker contract tests

- **Kafka**: consumer subscribed to resolved topic; assert headers (`traceId`, `correlationId`, custom map).
- **Rabbit**: `RabbitListener` on exchange + routing key = `eventType`.

## Load / contention (optional)

- Multiple application instances polling the same queue with `worker-queue-filter` unset vs partition by `queue_name` / `tenant`.
