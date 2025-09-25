package com.quickbite.loyalty;

import com.quickbite.order.OrderStatus;
import com.quickbite.order.Order;
import org.springframework.stereotype.Service;

/**
 * Service responsible for loyalty-related calculations.
 * Rule: Every 6th order (after 5 delivered orders) has delivery fee waived.
 */
@Service
public class LoyaltyService {

    private final com.quickbite.order.OrderRepository orderRepository;

    public LoyaltyService(com.quickbite.order.OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public boolean isFreeDeliveryApplicable(Long userId) {
        long deliveredCount = orderRepository.countByUserIdAndStatus(userId, OrderStatus.DELIVERED);
        return (deliveredCount + 1) % 6 == 0; // applies on 6,12,18,...
    }
}
