package com.core.kenny.demo.flashsaledemo.scheduler;

import com.core.kenny.demo.flashsaledemo.entity.FlashSaleProduct;
import com.core.kenny.demo.flashsaledemo.redis.FlashSaleRedisManager;
import com.core.kenny.demo.flashsaledemo.repository.FlashSaleProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Background scheduler responsible for pre-warming Redis with flash sale stock.
 * This ensures that inventory data is in memory before the high-concurrency event begins.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.features", name = "scheduler", havingValue = "true")
public class FlashSaleScheduler {

    private final FlashSaleProductRepository productRepository;
    private final FlashSaleRedisManager flashSaleRedisManager;

    /**
     * Scans for active or upcoming flash sale products every 3 minutes (180,000ms).
     * Pre-loads the stock quantity and calculates the TTL (Time-To-Live) based on campaign end time.
     */
    @Scheduled(fixedRate = 180000)
    public void refreshActiveFlashSaleProducts() {
        log.info("[SCHEDULER] Scanning for flash sale products to pre-warm Redis...");

        try {
            // 1. Fetch products from campaigns starting within 5 minutes or already running.
            List<FlashSaleProduct> activeProducts = productRepository.findActiveAndUpcomingProducts();

            if (activeProducts.isEmpty()) {
                log.info("[SCHEDULER] No active or upcoming products found.");
                return;
            }

            // 2. Load stock into Redis.
            // The preheatStock method internally prevents overwriting existing keys.
            activeProducts.forEach(product -> {
                flashSaleRedisManager.preheatStock(
                        product.getId(),
                        product.getAvailableQuantity(),
                        product.getCampaign().getEndTime()
                );
            });

            log.info("[SCHEDULER] Successfully pre-warmed {} products.", activeProducts.size());

        } catch (Exception e) {
            log.error("[SCHEDULER] Error during Redis pre-warming: {}", e.getMessage(), e);
        }
    }
}