package com.core.kenny.demo.flashsaledemo.service;

import com.core.kenny.demo.flashsaledemo.entity.FlashSaleProduct;
import com.core.kenny.demo.flashsaledemo.exception.BusinessException;
import com.core.kenny.demo.flashsaledemo.kafka.event.OrderEvent;
import com.core.kenny.demo.flashsaledemo.kafka.producer.OrderEventProducer;
import com.core.kenny.demo.flashsaledemo.redis.FlashSaleRedisManager;
import com.core.kenny.demo.flashsaledemo.repository.FlashSaleProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Core service for handling high-concurrency purchase requests.
 * Uses the 'Cache-Aside' and 'Async-Persistence' patterns.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FlashSaleService {

    private final OrderEventProducer producer;
    private final FlashSaleRedisManager redisManager;
    private final FlashSaleProductRepository flashSaleProductRepository;

    /**
     * Processes a purchase request using a non-blocking Redis-first approach.
     *
     * @return "ACCEPTED" if the order is queued for processing.
     * @throws BusinessException for stock-outs or duplicate purchases.
     */
    public String processPurchase(Long userId, Long productId) {
        log.info("Processing purchase request: User {} -> Product {}", userId, productId);

        // 1. Atomic Check & Decrement in Redis (Lua Script)
        // This takes ~1ms and prevents DB overloading.
        Long result = redisManager.tryOrder(userId, productId);

        if (result == 1) {
            // SUCCESS: Stock was reserved in Redis.
            try {
                // 2. Queue the event for background database persistence.
                // This is asynchronous; the user doesn't wait for MySQL.
                OrderEvent event = OrderEvent.builder()
                        .userId(userId)
                        .productId(productId)
                        .timestamp(LocalDateTime.now())
                        .build();

                producer.sendOrderEvent(event);

                return "ACCEPTED";
            } catch (Exception e) {
                log.error("Failed to queue order event for User {}. Rolling back Redis.", userId, e);

                // CRITICAL: Rollback Redis stock if Kafka sending fails,
                // otherwise we leak stock that was never actually sold.
                redisManager.rollbackRedisStock(userId, productId, true);

                throw new BusinessException("System busy, please try again.");
            }
        }

        // 3. Handle Business Rule Failures
        if (result == -1) {
            log.warn("Purchase denied: User {} has already reached the daily limit.", userId);
            throw new BusinessException("You have already purchased a flash sale product today.");
        } else {
            log.warn("Purchase denied: Product {} is out of stock.", productId);
            throw new BusinessException("Product is out of stock.");
        }
    }

    /**
     * Cache product details to avoid redundant lookups for every Kafka message.
     */
    @Cacheable(value = "products", key = "#productId", unless = "#result == null")
    public FlashSaleProduct getProductInfo(Long productId) {
        return flashSaleProductRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Flash sale product not found"));
    }
}