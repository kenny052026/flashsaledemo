package com.core.kenny.demo.flashsaledemo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Entity representing a Flash Sale event (Campaign).
 * Defines the timeframe and status for a group of discounted products.
 */
@Entity
@Table(name = "flash_sale_campaigns")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FlashSaleCampaign implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    /**
     * The current lifecycle stage of the campaign.
     * PENDING: Scheduled but not yet started.
     * ACTIVE: Currently ongoing (Stock should be in Redis).
     * FINISHED: Event has concluded.
     */
    @Enumerated(EnumType.STRING)
    private CampaignStatus status; // PENDING, ACTIVE, FINISHED

    /**
     * Relationship to products included in this specific campaign.
     */
    @OneToMany(mappedBy = "campaign", cascade = CascadeType.ALL)
    @ToString.Exclude // Prevent circular dependency logs
    @EqualsAndHashCode.Exclude
    private List<FlashSaleProduct> flashSaleProducts;

    public enum CampaignStatus {
        PENDING, ACTIVE, FINISHED
    }
}
