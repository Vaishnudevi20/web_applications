package com.quickbite.review.dto;

import jakarta.validation.constraints.*;

public record CreateReviewRequest(@NotNull Long productId,
                                  @Min(1) @Max(5) int rating,
                                  @Size(max = 500) String comment) { }
