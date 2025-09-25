package com.quickbite.review;

import com.quickbite.review.dto.CreateReviewRequest;
import com.quickbite.review.dto.ReviewDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<ReviewDto> create(@RequestBody @Valid CreateReviewRequest req) {
        return ResponseEntity.ok(service.create(req));
    }

    @GetMapping("/product/{productId}")
    public List<ReviewDto> listApproved(@PathVariable("productId") Long productId) { return service.listForProduct(productId); }

    @PostMapping("/admin/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ReviewDto approve(@PathVariable("id") Long id) { return service.approve(id); }

    @PostMapping("/{id}/helpful")
    public ReviewDto helpful(@PathVariable("id") Long id) { return service.markHelpful(id); }

    @GetMapping("/product/{productId}/average")
    public double average(@PathVariable("productId") Long productId) { return service.averageRatingForProduct(productId); }
}
