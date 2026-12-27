package com.jai.tomato_live.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

// One row per webhook event id we have processed, so a replayed event is ignored.
@Document("payment_events")
public class PaymentEvent {
    @Id
    private String id;
    private String orderId;
    private double amount;
    private long receivedAt;

    public PaymentEvent(String id, String orderId, double amount, long receivedAt) {
        this.id = id;
        this.orderId = orderId;
        this.amount = amount;
        this.receivedAt = receivedAt;
    }

    public String getId() { return id; }
    public String getOrderId() { return orderId; }
    public double getAmount() { return amount; }
    public long getReceivedAt() { return receivedAt; }
}
