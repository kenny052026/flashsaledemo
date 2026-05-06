package com.core.kenny.demo.flashsaledemo.kafka.consumer;

import com.core.kenny.demo.flashsaledemo.entity.Order;
import com.core.kenny.demo.flashsaledemo.entity.FlashSaleProduct;
import com.core.kenny.demo.flashsaledemo.entity.User;
import com.core.kenny.demo.flashsaledemo.exception.BusinessException;
import com.core.kenny.demo.flashsaledemo.kafka.event.OrderEvent;
import com.core.kenny.demo.flashsaledemo.redis.FlashSaleRedisManager;
import com.core.kenny.demo.flashsaledemo.repository.FlashSaleProductRepository;
import com.core.kenny.demo.flashsaledemo.repository.OrderRepository;
import com.core.kenny.demo.flashsaledemo.repository.UserRepository;
import com.core.kenny.demo.flashsaledemo.service.FlashSaleService;
import com.core.kenny.demo.flashsaledemo.service.OrderProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Consumer responsible for processing orders asynchronously from Kafka.
 * It synchronizes the Redis stock reservation with the Database and handles payments.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.features", name = "consumer", havingValue = "true")
public class OrderEventConsumer {
    private final OrderRepository orderRepository;
    private final FlashSaleRedisManager flashSaleRedisManager;
    private final OrderProcessor orderProcessor;

    @KafkaListener(topics = "flash_sale_orders", groupId = "flashsale-group")
    public void consume(OrderEvent event) {
        log.info("Processing order for User: {} - Product: {}", event.getUserId(), event.getProductId());

        try {
            // Step 1: Check idempotency OUTSIDE transaction to save DB resources
            if (orderRepository.existsByUserIdAndFlashSaleProductId(event.getUserId(), event.getProductId())) {
                handleDuplicate(event, false);
                return;
            }

            // Step 2: Delegate the business logic to a Transactional method
            orderProcessor.process(event);

        } catch (DataIntegrityViolationException e) {
            log.warn("DB Idempotency triggered for User {}", event.getUserId());
            handleDuplicate(event, false);
        } catch (BusinessException e) {
            log.error("Business error: {}", e.getMessage());
            // No retry for business logic failure (e.g., insufficient balance)
        } catch (Exception e) {
            log.error("Technical error, triggering Kafka retry", e);
            throw e; // Rethrow for Kafka retry
        }
    }

    /**
     * Handles stock rollbacks in Redis when a duplicate is found or processing fails.
     *
     * @param event The order event details.
     * @param rollbackUserStock If true, increments Redis stock. If false, only clears the user's purchase status.
     */
    private void handleDuplicate(OrderEvent event, boolean rollbackUserStock) {
        flashSaleRedisManager.rollbackRedisStock(event.getUserId(), event.getProductId(), rollbackUserStock);
        log.warn("Duplicate/Error handled for User {} - Product {}", event.getUserId(), event.getProductId());
    }
}
