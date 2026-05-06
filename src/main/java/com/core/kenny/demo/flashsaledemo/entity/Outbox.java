package com.core.kenny.demo.flashsaledemo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Entity implementing the Transactional Outbox pattern.
 * Ensures that database updates and Kafka message publishing happen atomically.
 */
@Entity
@Table(name = "outbox")
@Getter
@Setter
@Builder @NoArgsConstructor
@AllArgsConstructor
public class Outbox implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The type of event being stored (e.g., "ORDER_CREATED", "STOCK_UPDATED").
     * Helps the relay service determine which Kafka topic to route the message to.
     */
    @Column(name = "event_type")
    private String eventType;

    /**
     * The actual event data serialized as a JSON string.
     */
    @Column(columnDefinition = "json")
    private String payload;

    /**
     * Current status of the message relay.
     * PENDING: Initial state, waiting to be sent to Kafka.
     * SENT: Successfully published to the message broker.
     * FAILED: Max retries reached or terminal error encountered.
     */
    @Enumerated(EnumType.STRING)
    private OutboxStatus status = OutboxStatus.PENDING;

    /**
     * Tracks the number of delivery attempts to handle transient Kafka failures.
     */
    @Column(name = "retry_count")
    private int retryCount = 0;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum OutboxStatus { PENDING, SENT, FAILED }
}
