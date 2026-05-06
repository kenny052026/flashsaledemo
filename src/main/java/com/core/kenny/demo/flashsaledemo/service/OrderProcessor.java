package com.core.kenny.demo.flashsaledemo.service;

import com.core.kenny.demo.flashsaledemo.entity.FlashSaleProduct;
import com.core.kenny.demo.flashsaledemo.entity.User;
import com.core.kenny.demo.flashsaledemo.entity.Order;
import com.core.kenny.demo.flashsaledemo.exception.BusinessException;
import com.core.kenny.demo.flashsaledemo.kafka.event.OrderEvent;
import com.core.kenny.demo.flashsaledemo.redis.FlashSaleRedisManager;
import com.core.kenny.demo.flashsaledemo.repository.FlashSaleProductRepository;
import com.core.kenny.demo.flashsaledemo.repository.OrderRepository;
import com.core.kenny.demo.flashsaledemo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dedicated component to handle the transactional boundary of order processing.
 * Separating this from the Kafka Consumer prevents "UnexpectedRollbackException"
 * and ensures that Database Locks (Pessimistic Locking) have a valid transaction context.
 */
@Service
@RequiredArgsConstructor
public class OrderProcessor {
    private final UserRepository userRepository;
    private final FlashSaleProductRepository flashSaleProductRepository;
    private final OrderRepository orderRepository;
    private final FlashSaleService flashSaleService;
    private final FlashSaleRedisManager flashSaleRedisManager;

    /**
     * Executes the core business logic of a flash sale purchase.
     * All database operations within this method are atomic.
     *
     * @param event The order event consumed from Kafka.
     * @throws BusinessException if balance is insufficient or user is not found.
     */
    @Transactional
    public void process(OrderEvent event) {
        // 1. Acquire Database Lock:
        // findByIdWithLock executes 'SELECT ... FOR UPDATE'.
        // This prevents other concurrent transactions from modifying the same user balance
        // until this transaction commits or rolls back.
        User user = userRepository.findByIdWithLock(event.getUserId())
                .orElseThrow(() -> new BusinessException("User not found"));

        // 2. Fetch Product Info:
        // By calling flashSaleService (a separate Bean), Spring's @Cacheable
        // will trigger correctly, avoiding redundant DB queries for hot product data.
        FlashSaleProduct flashSaleProduct = flashSaleService.getProductInfo(event.getProductId());
        BigDecimal salePrice = flashSaleProduct.getFlashPrice();

        // 3. Financial Validation:
        // Ensure the user's actual DB balance covers the flash sale price.
        if (user.getBalance().compareTo(salePrice) < 0) {
            // Rollback Redis stock reservation as the financial transaction cannot proceed
            flashSaleRedisManager.rollbackRedisStock(event.getUserId(), event.getProductId(), true);
            throw new BusinessException("Insufficient balance");
        }

        // 4. Atomic Stock Reduction:
        // We perform a conditional update at the DB level as a final safety check against overselling.
        int updatedRows = flashSaleProductRepository.decreaseStock(event.getProductId());
        if (updatedRows > 0) {
            // 5. Deduct Balance and Persist Order:
            // Since we are inside @Transactional, if orderRepository.save fails,
            // the user balance deduction will also roll back automatically.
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
        } else {
            // Edge case: Redis thought there was stock, but DB is already empty.
            flashSaleRedisManager.rollbackRedisStock(event.getUserId(), event.getProductId(), true);
            throw new BusinessException("Database stock exhausted");
        }
    }
}