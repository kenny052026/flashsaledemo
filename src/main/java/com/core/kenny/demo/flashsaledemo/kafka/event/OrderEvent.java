package com.core.kenny.demo.flashsaledemo.kafka.event;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Event message sent to Kafka after a successful stock reservation in Redis.
 * This object contains all the necessary data to persist an Order in the database.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEvent {

    /**
     * Unique identifier of the user who made the purchase.
     */
    private Long userId;

    /**
     * Unique identifier of the FlashSaleProduct.
     */
    private Long productId;

    /**
     * The unit price at the moment of the flash sale.
     */
    private BigDecimal price;

    /**
     * Total amount (useful if you decide to support multiple quantities per order).
     */
    private BigDecimal amount;

    /**
     * The ID of the campaign this product belongs to, for reporting and grouping.
     */
    private Long campaignId;

    /**
     * The exact time the stock was successfully deducted in Redis.
     */
    private LocalDateTime timestamp;
}
