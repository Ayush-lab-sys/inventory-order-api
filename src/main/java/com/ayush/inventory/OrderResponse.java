package com.ayush.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, String customerName, OrderStatus status,
                            BigDecimal totalAmount, Instant createdAt,
                            List<OrderItemResponse> items) {}