package com.core.kenny.demo.flashsaledemo.scheduler;

import com.core.kenny.demo.flashsaledemo.entity.Outbox;
import com.core.kenny.demo.flashsaledemo.kafka.event.OrderEvent;
import com.core.kenny.demo.flashsaledemo.kafka.producer.OrderEventProducer;
import com.core.kenny.demo.flashsaledemo.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The Message Relay component of the Outbox Pattern.
 * It polls the database for pending events and publishes them to Kafka.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.features", name = "scheduler", havingValue = "true")
public class OutboxWorker {

    private final OutboxRepository outboxRepository;
    private final OrderEventProducer producer;
    private final ObjectMapper objectMapper;

    /**
     * [FUTURE CAPABILITY] Transactional Outbox Relay.
     *
     * This scheduler is currently disabled (commented out) because the system
     * is using a direct-to-Kafka approach for lower latency during the initial phase.
     *
     * PURPOSE WHEN ENABLED:
     * 1. Guarantees "At-Least-Once" delivery to Kafka even if the broker is down.
     * 2. Solves the Distributed Transaction problem between DB and Message Broker.
     * 3. Uses 'fixedDelay' to prevent overlapping executions and handle backpressure.
     *
     * ACTIVATE: Uncomment @Scheduled to switch from "Best-Effort" to "Guaranteed" delivery.
     */
//    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void processOutbox() {
        // Fetch a small batch to keep transactions short
        List<Outbox> pendingEvents = outboxRepository.findTop50ByStatusOrderByCreatedAtAsc(Outbox.OutboxStatus.PENDING);

        if (pendingEvents.isEmpty()) {
            return;
        }

        log.info("[OUTBOX] Processing {} pending events", pendingEvents.size());

        for (Outbox event : pendingEvents) {
            try {
                // 1. Reconstruct the OrderEvent from JSON payload
                OrderEvent orderEvent = objectMapper.readValue(event.getPayload(), OrderEvent.class);

                // 2. Publish to Kafka
                // Note: To be strictly consistent, this should wait for Kafka ACKs (.get()) 
                // OR handle the status update inside a producer callback.
                producer.sendOrderEvent(orderEvent);

                // 3. Mark as sent
                event.setStatus(Outbox.OutboxStatus.SENT);
                outboxRepository.save(event);

            } catch (Exception e) {
                log.error("[OUTBOX] Failed to process event ID: {}. Attempt: {}", event.getId(), event.getRetryCount(), e);

                // 4. Handle retries
                event.setRetryCount(event.getRetryCount() + 1);
                if (event.getRetryCount() > 5) {
                    event.setStatus(Outbox.OutboxStatus.FAILED);
                    log.error("[OUTBOX] Event ID: {} has reached max retries and is marked as FAILED.", event.getId());
                }
                outboxRepository.save(event);
            }
        }
    }
}