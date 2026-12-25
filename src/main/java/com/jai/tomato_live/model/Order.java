package com.jai.tomato_live.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("orders")
public class Order {
    @Id
    private String id;
    private String customerId;
    private String restaurantId;
    private String riderId;
    private OrderStatus status;
    private double total;
    @Indexed(unique = true)private String idempotencyKey;

    public Order(String restaurantId , double total , String customerId , String idempotencyKey) {
        this.restaurantId = restaurantId;
        this.total = total;
        this.customerId = customerId;
        this.idempotencyKey = idempotencyKey;
        this.status = OrderStatus.PLACED;
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getRestaurantId() {
        return restaurantId;
    }

    public String getRiderId() {
        return riderId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public double getTotal() {
        return total;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public void setRiderId(String riderId) {
        this.riderId = riderId;
    }
}
