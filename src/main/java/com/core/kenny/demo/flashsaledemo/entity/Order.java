package com.core.kenny.demo.flashsaledemo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity representing a customer's order during a flash sale.
 * This entity is typically persisted asynchronously by a Kafka consumer
 * after the stock has been successfully reserved in Redis.
 */
@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The date of the sale, used primarily for partitioning or reporting.
     */
    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "flash_sale_product_id", nullable = false)
    private Long flashSaleProductId;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    /**
     * Total transaction amount for the order.
     */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    /**
     * Order status used to track the fulfillment progress.
     */
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "ENUM('SUCCESS', 'FAILED')")
    private OrderStatus status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    /**
     * JPA Lifecycle hook to automatically set default values before persisting.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.saleDate == null) {
            this.saleDate = LocalDate.now();
        }
        if (this.status == null) {
            this.status = OrderStatus.SUCCESS;
        }
    }

    public enum OrderStatus {
        SUCCESS, FAILED
    }
}