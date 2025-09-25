package com.quickbite.review.dto;

import java.time.Instant;

public record ReviewDto(Long id,
                        Long productId,
                        String productName,
                        int rating,
                        String comment,
                        boolean approved,
                        int helpfulVotes,
                        Instant createdAt) { }
