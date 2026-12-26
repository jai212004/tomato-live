package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.CreateOrderRequest;
import com.jai.tomato_live.model.Order;
import com.jai.tomato_live.model.OrderStatus;
import com.jai.tomato_live.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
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
    public Order getById(String id){
        return orderRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("order not found"));
    }
    public Order updateStatus(String id , OrderStatus next){
        Order order = getById(id);
        if(!order.getStatus().canMoveTo(next)){
            throw new IllegalStateException("cannot move from " +
                    order.getStatus() + " to " + next);
        }
        order.setStatus(next);
        return orderRepository.save(order);
    }
}
