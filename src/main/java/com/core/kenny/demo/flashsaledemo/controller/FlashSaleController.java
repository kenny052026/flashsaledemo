package com.core.kenny.demo.flashsaledemo.controller;

import com.core.kenny.demo.flashsaledemo.dto.request.PurchaseRequest;
import com.core.kenny.demo.flashsaledemo.service.FlashSaleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Map;

/**
 * Controller for handling high-concurrency flash sale purchase requests.
 */
@RestController
@RequestMapping("/api/v1/flash-sale")
@RequiredArgsConstructor
@Slf4j
public class FlashSaleController {
    private final FlashSaleService flashSaleService;

    /**
     * Processes a flash sale purchase request.
     * Uses asynchronous processing: returns a success message while the order is queued.
     *
     * @param request   Contains the product details.
     * @param principal Authenticated user identity provided by Spring Security.
     * @return 202 Accepted status with the processing state.
     */
    @PostMapping("/purchase")
    public ResponseEntity<?> purchase(@RequestBody PurchaseRequest request, Principal principal) {
        // Retrieve userId from Principal (populated by JwtAuthenticationFilter)
        Long userId = Long.parseLong(principal.getName());

        log.info("Received purchase request - UserID: {}, ProductID: {}", userId, request.getProductId());

        // Process purchase via Redis Lua script and Kafka queuing
        String status = flashSaleService.processPurchase(userId, request.getProductId());

        return ResponseEntity.accepted().body(Map.of(
                "message", "Request accepted. Please check your order history in a few seconds.",
                "status", status
        ));
    }
}
