package com.core.kenny.demo.flashsaledemo.repository;

import com.core.kenny.demo.flashsaledemo.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

/**
 * Repository for managing flash sale orders.
 * Focuses on idempotency checks to ensure data integrity during asynchronous processing.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Checks if a user has already made any purchase on a specific date.
     * Useful for daily limit business rules (e.g., "Only 1 flash sale item per day").
     */
    boolean existsByUserIdAndSaleDate(Long userId, LocalDate saleDate);

    /**
     * Checks if a user has already purchased this specific flash sale product.
     * Essential for the Kafka Consumer to prevent duplicate orders caused by
     * network retries or multiple clicks.
     */
    boolean existsByUserIdAndFlashSaleProductId(Long userId, Long flashSaleProductId);
}