package com.core.kenny.demo.flashsaledemo.repository;

import com.core.kenny.demo.flashsaledemo.entity.FlashSaleProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Repository for managing flash sale product data and inventory synchronization.
 */
@Repository
public interface FlashSaleProductRepository extends JpaRepository<FlashSaleProduct, Long> {

    /**
     * Retrieves products for campaigns that are currently ACTIVE.
     * Used for displaying the live flash sale list to users.
     */
    @Query("SELECT f FROM FlashSaleProduct f JOIN f.campaign c " +
            "WHERE c.startTime <= CURRENT_TIMESTAMP AND c.endTime >= CURRENT_TIMESTAMP " +
            "AND c.status = 'ACTIVE'")
    List<FlashSaleProduct> findActiveFlashSaleProducts();

    /**
     * Finds products belonging to active campaigns starting within the next 5 minutes.
     * This is critical for the "Data Preloader" to identify which stocks need to
     * be pushed to Redis immediately.
     */
    @Query(value = "SELECT f.* FROM flash_sale_products f " +
            "JOIN flash_sale_campaigns c ON f.campaign_id = c.id " +
            "WHERE c.start_time <= DATE_ADD(NOW(), INTERVAL 5 MINUTE) " +
            "AND c.end_time >= NOW() " +
            "AND c.status = 'ACTIVE'", nativeQuery = true)
    List<FlashSaleProduct> findActiveAndUpcomingProducts();

    /**
     * Performs an atomic database stock decrement.
     * The condition 'availableQuantity > 0' acts as a final safety barrier (Pessimistic check)
     * to prevent negative stock in the DB, even if Redis somehow allowed it.
     *
     * @return the number of rows affected (1 for success, 0 if out of stock).
     */
    @Modifying
    @Transactional
    @Query("UPDATE FlashSaleProduct f SET f.availableQuantity = f.availableQuantity - 1 " +
            "WHERE f.id = :id AND f.availableQuantity > 0")
    int decreaseStock(@Param("id") Long id);
}