package com.quickbite.cart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartSummaryDto(List<CartItemDto> items, BigDecimal subtotal, int totalItems) {}