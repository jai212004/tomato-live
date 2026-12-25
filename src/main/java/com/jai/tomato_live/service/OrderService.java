package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.CreateOrderRequest;
import com.jai.tomato_live.model.Order;
import com.jai.tomato_live.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class OrderService {
    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }
    public Order create(CreateOrderRequest request , String customerId , String idempotencyKey){
        Optional<Order> existing = orderRepository.findByIdempotencyKey(idempotencyKey);
        if(existing.isPresent()){
            return existing.get();
        }
        Order order = new Order(request.restaurantId() , request.total() , customerId , idempotencyKey);
        return orderRepository.save(order);
    }
}
