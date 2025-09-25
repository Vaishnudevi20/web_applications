package com.quickbite.order.dto;

import com.quickbite.order.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(Long id,
                       OrderStatus status,
                       boolean freeDeliveryApplied,
                       BigDecimal subtotalAmount,
                       BigDecimal deliveryFee,
                       BigDecimal discountAmount,
                       BigDecimal totalAmount,
                       List<OrderItemDto> items,
                       Instant createdAt) { }
