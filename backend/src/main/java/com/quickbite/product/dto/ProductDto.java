package com.quickbite.product.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductDto(Long id,
                         String name,
                         String description,
                         BigDecimal price,
                         Long categoryId,
                         String categoryName,
                         String imagePath,
                         boolean active,
                         Instant createdAt,
                         Instant updatedAt) { }
