package com.jai.tomato_live.repository;

import com.jai.tomato_live.model.Restaurant;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RestaurantRepository extends MongoRepository<Restaurant , String> {
}
