package com.core.kenny.demo.flashsaledemo.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ProductResponse {
    private Long id;
    private String name;
    private BigDecimal flashPrice;
    private Integer availableQuantity;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
