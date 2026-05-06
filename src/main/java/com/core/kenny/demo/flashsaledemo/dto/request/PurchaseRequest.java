package com.core.kenny.demo.flashsaledemo.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for flash sale purchase requests.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseRequest {

    /**
     * The unique identifier of the product the user wants to buy.
     * This ID is used by the Redis Lua script to check stock levels.
     */
    @NotNull(message = "Product ID cannot be null")
    private Long productId;
}
