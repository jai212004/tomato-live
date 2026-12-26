package com.jai.tomato_live.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("restaurants")
public class Restaurant {
    @Id
    private String id;
    private String name;
    private double lat;
    private double lng;
}
