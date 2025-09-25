package com.quickbite.order;

import com.quickbite.order.dto.OrderDto;
import com.quickbite.order.dto.OrderItemDto;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class OrderMapper {
    public OrderDto toDto(Order order) {
        return new OrderDto(order.getId(),
                order.getStatus(),
                order.isFreeDeliveryApplied(),
                order.getSubtotalAmount(),
                order.getDeliveryFee(),
                order.getDiscountAmount(),
                order.getTotalAmount(),
                order.getItems().stream().map(i -> new OrderItemDto(
                        i.getProduct().getId(),
                        i.getProductNameSnapshot(),
                        i.getQuantity(),
                        i.getUnitPrice(),
                        i.getLineTotal()
                )).collect(Collectors.toList()),
                order.getCreatedAt());
    }
}
