package com.quickbite.product.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record UpdateProductRequest(@NotBlank @Size(max = 120) String name,
                                   @Size(max = 500) String description,
                                   @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
                                   @NotNull Long categoryId,
                                   @Size(max = 255) String imagePath,
                                   Boolean active,
                                   @Min(0) Integer stock) { }
