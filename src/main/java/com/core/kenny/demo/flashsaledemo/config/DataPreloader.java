package com.core.kenny.demo.flashsaledemo.config;

import com.core.kenny.demo.flashsaledemo.entity.FlashSaleProduct;
import com.core.kenny.demo.flashsaledemo.repository.FlashSaleProductRepository;
import com.core.kenny.demo.flashsaledemo.redis.FlashSaleRedisManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.features", name = "preloader", havingValue = "true")
public class DataPreloader implements CommandLineRunner {

    private final FlashSaleProductRepository productRepository;
    private final FlashSaleRedisManager redisManager;

    @Override
    @Transactional(readOnly = true)
    public void run(String... args) {
        log.info("Starting data pre-warm: loading stock levels into Redis...");

        // Fetch products belonging to active or upcoming campaigns
        List<FlashSaleProduct> activeProducts = productRepository.findActiveAndUpcomingProducts();

        if (activeProducts.isEmpty()) {
            log.warn("No active or upcoming flash sale products found to pre-warm.");
            return;
        }

        activeProducts.forEach(product -> {
            // Warming up Redis with product stock and setting TTL based on campaign end time
            redisManager.preheatStock(product.getId(), product.getAvailableQuantity(), product.getCampaign().getEndTime());
        });

        log.info("Data pre-warming completed. Total products loaded: {}", activeProducts.size());
    }
}