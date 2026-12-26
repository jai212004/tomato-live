package com.jai.tomato_live.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OfferItem(
        @JsonProperty("offer_id") String offerId,
        @JsonProperty("order_id") String orderId
) {
}
