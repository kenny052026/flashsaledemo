package com.core.kenny.demo.flashsaledemo.repository;

import com.core.kenny.demo.flashsaledemo.entity.Outbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for managing the Outbox table.
 * Used by the background relay service to fetch and process pending messages.
 */
@Repository
public interface OutboxRepository extends JpaRepository<Outbox, Long> {

    /**
     * Fetches a small batch of messages to process.
     * Batching (Top 50) prevents memory issues and long-running transactions
     * if the outbox table grows large during peak flash sale traffic.
     *
     * @param status The status to filter by (usually OutboxStatus.PENDING).
     * @return A list of messages ordered by age (FIFO - First In, First Out).
     */
    List<Outbox> findTop50ByStatusOrderByCreatedAtAsc(Outbox.OutboxStatus status);
}