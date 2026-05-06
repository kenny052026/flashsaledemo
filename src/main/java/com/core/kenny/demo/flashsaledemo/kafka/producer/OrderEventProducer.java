package com.core.kenny.demo.flashsaledemo.kafka.producer;

import com.core.kenny.demo.flashsaledemo.kafka.event.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Service responsible for publishing order events to Kafka.
 * This acts as the bridge between the high-speed Redis stock check and
 * the asynchronous database persistence.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderEventProducer {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;
    private static final String TOPIC = "flash_sale_orders";

    /**
     * Sends an order event to Kafka asynchronously.
     * Uses the userId as the message key to maintain ordering for individual users.
     */
    public void sendOrderEvent(OrderEvent event) {
        log.info("Sending order event to Kafka: {}", event);

        // We use userId as the key to ensure all orders from the same user
        // land in the same Kafka partition, preserving sequence if needed.
        kafkaTemplate.send(TOPIC, String.valueOf(event.getUserId()), event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("Successfully sent message to topic {} partition {} offset {}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    } else {
                        // This block executes if Kafka is unreachable after internal retries
                        handleFailure(event, ex);
                    }
                });
    }

    /**
     * Critical error handling for failed message deliveries.
     */
    private void handleFailure(OrderEvent event, Throwable ex) {
        log.error("CRITICAL: Failed to send message to Kafka after retries! Event: {}", event, ex);

        // At this point, Redis has already decremented the stock.
        // If this message is lost, the DB won't update, and stock will be 'leaked'.

        // Recommended mitigations:
        // 1. Save to a 'failed_events' DB table for a background job to retry.
        // 2. Use the Transactional Outbox pattern (recommended for high-stakes sales).
        // 3. Trigger a critical alert for manual intervention.
    }
}