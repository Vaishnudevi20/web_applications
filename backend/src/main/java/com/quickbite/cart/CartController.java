package com.quickbite.cart;

import com.quickbite.cart.dto.CartSummaryDto;
import com.quickbite.cart.dto.UpdateCartRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
@PreAuthorize("hasRole('USER')")
public class CartController {

    private final CartService service;

    public CartController(CartService service) { this.service = service; }

    @GetMapping
    public CartSummaryDto get() { return service.getCart(); }

    @PostMapping("/item")
    public CartSummaryDto upsert(@RequestBody UpdateCartRequest req) { return service.updateItem(req); }

    @DeleteMapping
    public CartSummaryDto clear() { return service.clear(); }
}