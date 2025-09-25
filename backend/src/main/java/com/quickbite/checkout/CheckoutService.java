package com.quickbite.checkout;

import com.quickbite.cart.CartItem;
import com.quickbite.cart.CartItemRepository;
import com.quickbite.order.*;
import com.quickbite.product.Product;
import com.quickbite.user.User;
import com.quickbite.user.UserRepository;
import com.quickbite.loyalty.LoyaltyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CheckoutService {

    private final CartItemRepository cartRepo;
    private final OrderRepository orderRepository;
    private final LoyaltyService loyaltyService;
    private final UserRepository userRepository;
    private final OrderMapper orderMapper;

    public CheckoutService(CartItemRepository cartRepo, OrderRepository orderRepository, LoyaltyService loyaltyService, UserRepository userRepository, OrderMapper orderMapper) {
        this.cartRepo = cartRepo;
        this.orderRepository = orderRepository;
        this.loyaltyService = loyaltyService;
        this.userRepository = userRepository;
        this.orderMapper = orderMapper;
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        return userRepository.findByEmail(email).orElseThrow();
    }

    @Transactional
    public CheckoutSummary checkout() {
        User user = currentUser();
        List<CartItem> items = cartRepo.findByUser(user);
        if (items.isEmpty()) throw new IllegalArgumentException("Cart is empty");

        boolean freeDelivery = loyaltyService.isFreeDeliveryApplicable(user.getId());
        BigDecimal subtotal = BigDecimal.ZERO;
        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.NEW);
        order.setFreeDeliveryApplied(freeDelivery);

        for (CartItem ci : items) {
            Product p = ci.getProduct();
            if (!p.isActive()) throw new IllegalArgumentException("Product inactive: " + p.getId());
            if (p.getStock() < ci.getQuantity()) throw new IllegalArgumentException("Insufficient stock for product " + p.getId());
            p.setStock(p.getStock() - ci.getQuantity());
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(p);
            oi.setProductNameSnapshot(p.getName());
            oi.setUnitPrice(p.getPrice());
            oi.setQuantity(ci.getQuantity());
            oi.setLineTotal(p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            order.getItems().add(oi);
            subtotal = subtotal.add(oi.getLineTotal());
        }
        order.setSubtotalAmount(subtotal);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setDeliveryFee(freeDelivery ? BigDecimal.ZERO : BigDecimal.valueOf(30));
        order.setTotalAmount(subtotal.add(order.getDeliveryFee()));

        Order saved = orderRepository.save(order);
        cartRepo.deleteByUser(user); // clear cart

        return new CheckoutSummary(orderMapper.toDto(saved), subtotal, order.getDeliveryFee(), order.getTotalAmount(), freeDelivery);
    }

    public record CheckoutSummary(com.quickbite.order.dto.OrderDto order,
                                  BigDecimal subtotal,
                                  BigDecimal deliveryFee,
                                  BigDecimal total,
                                  boolean freeDeliveryApplied) {}
}