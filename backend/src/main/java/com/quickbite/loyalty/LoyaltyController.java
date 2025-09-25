package com.quickbite.loyalty;

import com.quickbite.order.OrderRepository;
import com.quickbite.order.OrderStatus;
import com.quickbite.user.User;
import com.quickbite.user.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/loyalty")
@PreAuthorize("hasRole('USER')")
public class LoyaltyController {

    public record LoyaltyStatus(long ordersCompleted, long ordersUntilFree, boolean nextFree) {}

    private final OrderRepository orderRepository;
    private final LoyaltyService loyaltyService;
    private final UserRepository userRepository;

    public LoyaltyController(OrderRepository orderRepository, LoyaltyService loyaltyService, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.loyaltyService = loyaltyService;
        this.userRepository = userRepository;
    }

    @GetMapping("/status")
    public LoyaltyStatus status() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        User user = userRepository.findByEmail(email).orElseThrow();
        long delivered = orderRepository.countByUserIdAndStatus(user.getId(), OrderStatus.DELIVERED);
        boolean nextFree = loyaltyService.isFreeDeliveryApplicable(user.getId());
        long mod = (delivered + 1) % 6;
        long until = (mod == 0) ? 0 : (6 - mod);
        return new LoyaltyStatus(delivered, until, nextFree);
    }
}