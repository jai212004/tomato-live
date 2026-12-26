package com.jai.tomato_live.repository;

import com.jai.tomato_live.model.Order;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface OrderRepository extends MongoRepository<Order, String> {
    public Optional<Order> findByIdempotencyKeyAndCustomerId(String idempotencyKey , String customerId);
}
