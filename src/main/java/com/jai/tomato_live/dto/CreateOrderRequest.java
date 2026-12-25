package com.jai.tomato_live.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(@NotBlank String restaurantId,
        @Positive double total) {
}
