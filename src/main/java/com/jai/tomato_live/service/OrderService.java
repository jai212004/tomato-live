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
        Optional<Order> existing = orderRepository.findByIdempotencyKeyAndCustomerId(idempotencyKey , customerId);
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
    public Order updateStatus(String id , OrderStatus next , String role){
        Order order = getById(id);
        checkRole(role , order , next);
        if(!order.getStatus().canMoveTo(next)){
            throw new IllegalStateException("cannot move from " +
                    order.getStatus() + " to " + next);
        }
        order.setStatus(next);
        return orderRepository.save(order);
    }
    private void checkRole(String role , Order order , OrderStatus next) {
        boolean allowed = switch(role){
            case "ROLE_ADMIN" -> true;
            case "ROLE_RESTAURANT" -> next == OrderStatus.ACCEPTED || next == OrderStatus.READY || next == OrderStatus.CANCELLED;
            case "ROLE_RIDER" -> next == OrderStatus.PICKED_UP || next == OrderStatus.DELIVERED;
            case "ROLE_CUSTOMER" -> order.getStatus().equals(OrderStatus.PLACED) && next == OrderStatus.CANCELLED;
            default -> false;
        };
        if(!allowed){
            throw new org.springframework.security.access.AccessDeniedException("your role cannot set to " + next);
        }
    }
}
