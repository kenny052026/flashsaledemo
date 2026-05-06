package com.core.kenny.demo.flashsaledemo.entity;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Entity representing a specific product within a Flash Sale campaign.
 * This links a generic product to a campaign with special pricing and stock levels.
 */
@Entity
@Table(name = "flash_sale_products")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FlashSaleProduct implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The parent campaign this product belongs to.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id")
    private FlashSaleCampaign campaign;

    /**
     * Reference to the base product details (name, description, etc.).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    /**
     * The discounted price specifically for this flash sale event.
     */
    @Column(name = "flash_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal flashPrice;

    /**
     * The initial stock allocated for this flash sale.
     */
    @Column(name = "total_quantity", nullable = false)
    private Integer totalQuantity;

    /**
     * The remaining stock in the database.
     * Note: In a flash sale, the source of truth for this during the event is Redis.
     */
    @Column(name = "available_quantity", nullable = false)
    private Integer availableQuantity;

    /**
     * Optimistic locking version to prevent lost updates during
     * DB synchronization (after the Redis stock check).
     */
    @Version
    private Long version;
}