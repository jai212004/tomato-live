package com.jai.tomato_live.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("offers")
public class Offer {
    @Id
    private String id;
    private String orderId;
    private String riderId;
    private OfferStatus status;
    private long expiresAt;

    public Offer(String orderId , String riderId , long expiresAt){
        this.orderId = orderId;
        this.riderId = riderId;
        this.expiresAt = expiresAt;
        this.status = OfferStatus.PENDING;
    }

    public String getId() {
        return id;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getRiderId() {
        return riderId;
    }

    public OfferStatus getStatus() {
        return status;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public void setStatus(OfferStatus status) {
        this.status = status;
    }
}
