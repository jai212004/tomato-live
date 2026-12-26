package com.jai.tomato_live.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("riders")
public class Rider {
    @Id
    private String id;
    private int capacity;
    private int activeOrders;

    public Rider(String id, int capacity) {
        this.id = id;
        this.capacity = capacity;
    }

    public String getId() {
        return id;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getActiveOrders() {
        return activeOrders;
    }
}
