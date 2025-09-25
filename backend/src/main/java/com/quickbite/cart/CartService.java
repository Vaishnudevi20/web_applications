package com.quickbite.cart;

import com.quickbite.cart.dto.CartItemDto;
import com.quickbite.cart.dto.CartSummaryDto;
import com.quickbite.cart.dto.UpdateCartRequest;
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
import java.util.stream.Collectors;

@Service
@Transactional
public class CartService {

    private final CartItemRepository cartRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;

    public CartService(CartItemRepository cartRepo, ProductRepository productRepo, UserRepository userRepo) {
        this.cartRepo = cartRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        return userRepo.findByEmail(email).orElseThrow(() -> new IllegalStateException("User not found: " + email));
    }

    public CartSummaryDto getCart() {
        User user = currentUser();
        List<CartItem> items = cartRepo.findByUser(user);
        return toSummary(items);
    }

    public CartSummaryDto updateItem(UpdateCartRequest req) {
        if (req.quantity() < 0) throw new IllegalArgumentException("Quantity must be >=0");
        User user = currentUser();
        Product product = productRepo.findById(req.productId())
            .filter(p -> p.isActive())
            .orElseThrow(() -> new IllegalArgumentException("Product not found or inactive"));

        CartItem item = cartRepo.findByUserAndProduct(user, product).orElse(null);
        if (req.quantity() == 0) {
            if (item != null) cartRepo.delete(item);
        } else {
            if (item == null) {
                item = CartItem.builder().user(user).product(product).quantity(req.quantity()).build();
            } else {
                item.setQuantity(req.quantity());
            }
            cartRepo.save(item);
        }
        return getCart();
    }

    public CartSummaryDto clear() {
        User user = currentUser();
        cartRepo.deleteByUser(user);
        return getCart();
    }

    private CartSummaryDto toSummary(List<CartItem> items) {
        List<CartItemDto> dtos = items.stream().map(ci -> {
            BigDecimal price = ci.getProduct().getPrice();
            BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(ci.getQuantity()));
            return new CartItemDto(ci.getProduct().getId(), ci.getProduct().getName(), price, ci.getQuantity(), lineTotal);
        }).collect(Collectors.toList());
        BigDecimal subtotal = dtos.stream().map(CartItemDto::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        int totalItems = dtos.stream().mapToInt(CartItemDto::quantity).sum();
        return new CartSummaryDto(dtos, subtotal, totalItems);
    }
}