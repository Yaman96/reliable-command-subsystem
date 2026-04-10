package com.yaman.reliable.subsystem.outbox.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, Long> {

    Optional<OutboxEventEntity> findByTenantKeyAndIdempotencyKey(String tenantKey, String idempotencyKey);

    @Query(value = """
            SELECT * FROM subsystem_outbox_event e
            WHERE e.status IN ('PENDING','FAILED_RETRY')
              AND e.next_run_at <= :now
              AND e.cancelled_at IS NULL
              AND (e.deadline_at IS NULL OR e.deadline_at > :now)
            ORDER BY e.next_run_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEventEntity> lockNextBatch(@Param("now") Instant now, @Param("limit") int limit);

    @Query("SELECT COUNT(e) FROM OutboxEventEntity e WHERE e.status IN ('PENDING','FAILED_RETRY') AND e.cancelledAt IS NULL")
    long countPending();

    @Query("SELECT MIN(e.nextRunAt) FROM OutboxEventEntity e WHERE e.status IN ('PENDING','FAILED_RETRY') AND e.cancelledAt IS NULL")
    Instant oldestPendingNextRun();
}
