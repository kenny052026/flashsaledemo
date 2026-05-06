package com.core.kenny.demo.flashsaledemo;

import com.core.kenny.demo.flashsaledemo.kafka.consumer.OrderEventConsumer;
import com.core.kenny.demo.flashsaledemo.kafka.event.OrderEvent;
import com.core.kenny.demo.flashsaledemo.redis.FlashSaleRedisManager;
import com.core.kenny.demo.flashsaledemo.repository.FlashSaleProductRepository;
import com.core.kenny.demo.flashsaledemo.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Integration tests to verify the core flash sale logic,
 * including idempotency and database consistency.
 */
@SpringBootTest
@ActiveProfiles("test") // Uses application-test.yml
class FlashsaledemoApplicationTests {

    @Autowired
    private FlashSaleRedisManager redisManager;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private FlashSaleProductRepository productRepository;
    @Autowired
    private OrderEventConsumer orderEventConsumer;

    @Test
    void testIdempotency_ShouldNotCreateDuplicateOrders() {
        // Preparation: Clear previous data
        orderRepository.deleteAll();

        // Simulate an OrderEvent received from Kafka
        OrderEvent event = OrderEvent.builder()
                .userId(12345L)
                .productId(1L)
                .build();

        // 1st Execution: Should succeed and create 1 record
        orderEventConsumer.consume(event);

        // 2nd Execution: Should be ignored by the logic (Idempotency)
        orderEventConsumer.consume(event);

        long count = orderRepository.count();
        System.out.println(">>> ACTUAL COUNT IN DB: " + count);

        // Validation: Ensure the unique constraint or logic prevented a second row
        assertEquals(1, count, "Only one unique order should exist in the database.");
    }
}