package com.quickbite.checkout;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/checkout")
@PreAuthorize("hasRole('USER')")
public class CheckoutController {

    private final CheckoutService service;

    public CheckoutController(CheckoutService service) { this.service = service; }

    @PostMapping
    public CheckoutService.CheckoutSummary checkout() {
        return service.checkout();
    }
}