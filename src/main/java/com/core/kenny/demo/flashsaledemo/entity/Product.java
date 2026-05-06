package com.core.kenny.demo.flashsaledemo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Entity representing a standard product in the system.
 * This serves as the master record for items that can be part of flash sales.
 */
@Entity
@Table(name = "products")
@Getter @Setter
public class Product implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * Original price of the product outside of flash sale campaigns.
     */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal price;

    /**
     * Global stock level for the product.
     * Note: Flash sale stock is typically moved to a separate 'FlashSaleProduct' entity
     * to isolate inventory specifically for the event.
     */
    @Column(nullable = false)
    private Integer stock;

    /**
     * Optimistic locking version.
     * Critical for preventing lost updates when multiple administrative tasks
     * or background sync processes update the master product record simultaneously.
     */
    @Version
    private Integer version;
}