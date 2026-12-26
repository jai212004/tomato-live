package com.jai.tomato_live.dto;

import jakarta.validation.constraints.NotNull;

public record LocationRequest(@NotNull Double lat , @NotNull Double lng) {
}
