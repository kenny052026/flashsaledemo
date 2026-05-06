package com.core.kenny.demo.flashsaledemo.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Manages atomic operations in Redis for high-concurrency flash sales.
 * Uses Lua scripts to ensure that stock checks and user purchase restrictions
 * happen atomically (all or nothing).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FlashSaleRedisManager {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisScript<Long> stockScript;

    /**
     * Attempts to reserve stock for a user using a Lua script.
     * @return 1 if success, 0 if out of stock, -1 if user already purchased.
     */
    public Long tryOrder(Long userId, Long flashSaleProductId) {
        String stockKey = "flashsale:stock:" + flashSaleProductId;
        // Includes date in key to naturally reset limits for different sale days
        //String userKey = "flashsale:user_ordered:" + userId + ":" + flashSaleProductId + ":" + LocalDate.now();
        //Ràng buộc bắt buộc: Mỗi user chỉ được mua 1 sản phẩm flash sale trong 1 ngày
        String userKey = "flashsale:user_ordered:" + userId + ":" + LocalDate.now();

        return redisTemplate.execute(stockScript, List.of(stockKey, userKey));
    }

    /**
     * Pre-loads stock into Redis before the campaign starts (Pre-heating).
     * @param endTime Used to set the TTL so Redis automatically cleans up after the sale.
     */
    public void preheatStock(Long productId, Integer quantity, LocalDateTime endTime) {
        String stockKey = "flashsale:stock:" + productId;

        if (Boolean.FALSE.equals(redisTemplate.hasKey(stockKey))) {
            long ttl = calculateTTL(endTime);
            // Stock must be stored as a string or integer for the INCR/DECR operations
            redisTemplate.opsForValue().set(stockKey, String.valueOf(quantity));

            if (ttl > 0) {
                redisTemplate.expire(stockKey, Duration.ofSeconds(ttl));
            }

            log.info("Successfully preloaded Product ID: {} with Quantity: {} and TTL: {}s", productId, quantity, ttl);
        }
    }

    /**
     * Rolls back stock in Redis if the database transaction fails (e.g., insufficient funds).
     */
    public void rollbackRedisStock(Long userId, Long productId, boolean rollbackUser) {
        String stockKey = "flashsale:stock:" + productId;
        String userKey = "flashsale:user_ordered:" + userId + ":" + productId + ":" + LocalDate.now();

        // Increment the stock back
        redisTemplate.opsForValue().increment(stockKey);

        // Remove the "already ordered" flag if the failure was fixable (like a payment error)
        if (rollbackUser) {
            redisTemplate.delete(userKey);
        }

        log.info(">>> Stock returned and purchase rights reset for User: {} on Product: {}", userId, productId);
    }

    private long calculateTTL(LocalDateTime endTime) {
        return Duration.between(LocalDateTime.now(), endTime).getSeconds();
    }
}