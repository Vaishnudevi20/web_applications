package com.quickbite.order;

import com.quickbite.order.dto.CreateOrderRequest;
import com.quickbite.order.dto.OrderDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<OrderDto> create(@RequestBody @Valid CreateOrderRequest request) {
        return ResponseEntity.ok(service.create(request));
    }

    @GetMapping
    public List<OrderDto> myOrders() { return service.listForCurrentUser(); }

    @GetMapping("/{id}")
    public OrderDto one(@PathVariable("id") Long id) { return service.getOne(id); }

    public record UpdateStatusRequest(OrderStatus status) { }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderDto updateStatus(@PathVariable("id") Long id, @RequestBody UpdateStatusRequest req) {
        return service.updateStatus(id, req.status());
    }
}
