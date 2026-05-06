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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.Cacheable;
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
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final FlashSaleProductRepository flashSaleProductRepository;
    private final FlashSaleRedisManager flashSaleRedisManager;

    @Transactional
    @KafkaListener(topics = "flash_sale_orders", groupId = "flashsale-group")
    public void consume(OrderEvent event) {
        log.info("Processing order for User: {} - Product: {}", event.getUserId(), event.getProductId());

        try {
            // 1. Idempotency Check: Prevent duplicate orders if Kafka retries the message
            if (orderRepository.existsByUserIdAndFlashSaleProductId(event.getUserId(), event.getProductId())) {
                flashSaleRedisManager.rollbackRedisStock(event.getUserId(), event.getProductId(), false);
                log.warn("Duplicate order detected: User {} - Product {}", event.getUserId(), event.getProductId());
                return;
            }

            // 2. Lock User for balance update (Pessimistic Locking to ensure data integrity)
            User user = userRepository.findByIdWithLock(event.getUserId())
                    .orElseThrow(() -> new BusinessException("User not found"));

            // 3. Retrieve Product info (cached to reduce DB pressure)
            FlashSaleProduct flashSaleProduct = getProductInfo(event.getProductId());
            BigDecimal salePrice = flashSaleProduct.getFlashPrice();

            // 4. Double-check balance against actual DB value
            if (user.getBalance().compareTo(salePrice) < 0) {
                flashSaleRedisManager.rollbackRedisStock(event.getUserId(), event.getProductId(), true);
                log.error("User không đủ tiền");
                return;
            }

            // 5. Decrement DB stock (Atomic update to ensure stock doesn't go below zero)
            int updatedRows = flashSaleProductRepository.decreaseStock(event.getProductId());
            if (updatedRows > 0) {
                // 6. Thực thi trừ tiền và tạo đơn hàng
                user.setBalance(user.getBalance().subtract(salePrice));
                userRepository.save(user);

                Order order = Order.builder()
                        .userId(event.getUserId())
                        .flashSaleProductId(event.getProductId())
                        .campaignId(flashSaleProduct.getCampaign().getId())
                        .amount(salePrice)
                        .status(Order.OrderStatus.SUCCESS)
                        .saleDate(LocalDate.now())
                        .build();

                orderRepository.save(order);
                log.info(">>> Order successfully created! Order ID: {}", order.getId());
            } else {
                log.error(">>> Database stock exhausted for product: {}", event.getProductId());
            }
        } catch (Exception e) {
            log.error(">>> Order processing error: {}", e.getMessage(), e);
            // Re-throwing allows Kafka to retry the message based on your retry policy
            throw e;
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
