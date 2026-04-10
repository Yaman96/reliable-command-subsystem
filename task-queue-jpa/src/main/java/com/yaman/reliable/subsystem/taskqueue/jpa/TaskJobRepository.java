package com.yaman.reliable.subsystem.taskqueue.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TaskJobRepository extends JpaRepository<TaskJobEntity, Long> {

    Optional<TaskJobEntity> findByQueueNameAndTenantKeyAndIdempotencyKey(
            String queueName,
            String tenantKey,
            String idempotencyKey);

    @Query(value = """
            SELECT * FROM subsystem_task_job j
            WHERE j.status IN ('PENDING','SCHEDULED','FAILED_RETRY')
              AND j.next_run_at <= :now
              AND j.cancelled_at IS NULL
              AND (j.deadline_at IS NULL OR j.deadline_at > :now)
              AND (:queueFilter IS NULL OR j.queue_name = :queueFilter)
            ORDER BY j.priority DESC, j.next_run_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<TaskJobEntity> lockNextBatch(
            @Param("now") Instant now,
            @Param("limit") int limit,
            @Param("queueFilter") String queueFilter);

    @Query("SELECT COUNT(j) FROM TaskJobEntity j WHERE j.status IN ('PENDING','SCHEDULED','FAILED_RETRY') AND j.cancelledAt IS NULL")
    long countPending();

    @Query("SELECT MIN(j.nextRunAt) FROM TaskJobEntity j WHERE j.status IN ('PENDING','SCHEDULED','FAILED_RETRY') AND j.cancelledAt IS NULL")
    Instant oldestPendingNextRun();
}
