package com.quickbite.order;

import com.quickbite.audit.AuditAction;
import com.quickbite.audit.TrackAudit;
import com.quickbite.common.NotFoundException;
import com.quickbite.loyalty.LoyaltyService;
import com.quickbite.order.dto.CreateOrderRequest;
import com.quickbite.order.dto.OrderDto;
import com.quickbite.product.Product;
import com.quickbite.product.ProductRepository;
import com.quickbite.user.User;
import com.quickbite.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final LoyaltyService loyaltyService;
    private final OrderMapper mapper;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository, UserRepository userRepository, LoyaltyService loyaltyService, OrderMapper mapper) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.loyaltyService = loyaltyService;
        this.mapper = mapper;
    }

    @Transactional
    @TrackAudit(action = AuditAction.CREATE, entity = "Order")
    public OrderDto create(CreateOrderRequest request) {
        User user = currentUser();
        if (request.items().isEmpty()) throw new IllegalArgumentException("Order must contain at least one item");

        Order order = new Order();
        order.setUser(user);
    order.setStatus(OrderStatus.NEW);

        boolean freeDelivery = loyaltyService.isFreeDeliveryApplicable(user.getId());
        order.setFreeDeliveryApplied(freeDelivery);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (var itemReq : request.items()) {
            Product product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new NotFoundException("Product " + itemReq.productId() + " not found"));
            if (!product.isActive()) throw new IllegalArgumentException("Product " + product.getId() + " is inactive");
            if (itemReq.quantity() <= 0) throw new IllegalArgumentException("Quantity must be > 0");
            if (product.getStock() < itemReq.quantity()) {
                throw new IllegalArgumentException("Insufficient stock for product " + product.getId());
            }
            product.setStock(product.getStock() - itemReq.quantity());
            var item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setProductNameSnapshot(product.getName());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(itemReq.quantity());
            item.setLineTotal(product.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity())));
            order.getItems().add(item);
            subtotal = subtotal.add(item.getLineTotal());
        }
        order.setSubtotalAmount(subtotal);
        order.setDiscountAmount(BigDecimal.ZERO); // placeholder
        order.setDeliveryFee(freeDelivery ? BigDecimal.ZERO : BigDecimal.valueOf(30)); // flat fee
        order.setTotalAmount(subtotal.add(order.getDeliveryFee()).subtract(order.getDiscountAmount()));

        Order saved = orderRepository.save(order);
        return mapper.toDto(saved);
    }

    public List<OrderDto> listForCurrentUser() {
        User user = currentUser();
        return orderRepository.findAll().stream()
                .filter(o -> o.getUser().getId().equals(user.getId()))
                .map(mapper::toDto)
                .toList();
    }

    @Transactional
    @TrackAudit(action = AuditAction.UPDATE, entity = "Order", idParam = "id")
    public OrderDto updateStatus(Long id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id).orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
        OrderStatus current = order.getStatus();
        if (!isTransitionAllowed(current, newStatus)) {
            throw new IllegalArgumentException("Illegal status transition: " + current + " -> " + newStatus);
        }
        order.setStatus(newStatus);
        return mapper.toDto(order);
    }

    private boolean isTransitionAllowed(OrderStatus from, OrderStatus to) {
        if (from == to) return true; // idempotent
        return switch (from) {
            case NEW -> (to == OrderStatus.PREPARING || to == OrderStatus.CANCELED);
            case PREPARING -> (to == OrderStatus.DISPATCHED || to == OrderStatus.CANCELED);
            case DISPATCHED -> (to == OrderStatus.DELIVERED || to == OrderStatus.CANCELED);
            case DELIVERED, CANCELED -> false; // terminal
        };
    }

    public OrderDto getOne(Long id) {
        User user = currentUser();
        Order o = orderRepository.findById(id).orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
        if (!o.getUser().getId().equals(user.getId())) throw new NotFoundException("Order " + id + " not found");
        return mapper.toDto(o);
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) throw new IllegalStateException("No auth");
        String email = auth.getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new NotFoundException("User not found"));
    }
}
