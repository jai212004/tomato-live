package com.jai.tomato_live.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record EvalActorsRequest(int riders , int restaurants , int customers , Near near , @JsonProperty("rider_capacity") int riderCapacity) {
}
