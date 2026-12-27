package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.CreateOrderRequest;
import com.jai.tomato_live.model.Order;
import com.jai.tomato_live.model.OrderStatus;
import com.jai.tomato_live.model.Rider;
import com.jai.tomato_live.repository.OrderRepository;
import com.jai.tomato_live.repository.RestaurantRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final StringRedisTemplate redis;
    private final TrackingService trackingService;
    private final boolean paymentRequired;
    private final MongoTemplate mongoTemplate;

    public OrderService(OrderRepository orderRepository, RestaurantRepository restaurantRepository, StringRedisTemplate redis,
                        TrackingService trackingService, @Value("${payment.required}") boolean paymentRequired,
                        MongoTemplate mongoTemplate) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.redis = redis;
        this.trackingService = trackingService;
        this.paymentRequired = paymentRequired;
        this.mongoTemplate = mongoTemplate;
    }
    public Order create(CreateOrderRequest request , String customerId , String idempotencyKey , String role){
        if(!role.equals("ROLE_CUSTOMER")){
            throw new AccessDeniedException("Only customers can place orders");
        }
        String restaurantId = request.restaurantId();
        if(!restaurantRepository.existsById(restaurantId)){
            throw new NoSuchElementException("restaurant not found");
        }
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
        if(next == OrderStatus.ACCEPTED && paymentRequired && !order.isPaid()){
            throw new IllegalStateException("order is not paid yet");
        }
        order.setStatus(next);
        Order saved = orderRepository.save(order);
        if(next == OrderStatus.READY){
            redis.opsForList().leftPush("dispatch:queue" , order.getId());
        }
        if((next == OrderStatus.DELIVERED || next == OrderStatus.CANCELLED) && saved.getRiderId() != null){
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(saved.getRiderId()).and("activeOrders").gt(0)),
                    new Update().inc("activeOrders" , -1), Rider.class);
        }
        trackingService.onStatusChange(saved);
        return saved;
    }
    private void checkRole(String role , Order order , OrderStatus next) {
        boolean allowed = switch(role){
            case "ROLE_ADMIN" -> true;
            case "ROLE_RESTAURANT" -> next == OrderStatus.ACCEPTED || next == OrderStatus.READY || next == OrderStatus.CANCELLED;
            case "ROLE_RIDER" -> next == OrderStatus.PICKED_UP || next == OrderStatus.DELIVERED;
            case "ROLE_CUSTOMER" -> order.getStatus().equals(OrderStatus.PLACED) && next == OrderStatus.CANCELLED;
            default -> false;
        };
        if(!allowed) {
            throw new org.springframework.security.access.AccessDeniedException("your role cannot set to " + next);
        }
    }
}
