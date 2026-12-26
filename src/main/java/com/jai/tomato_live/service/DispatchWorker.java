package com.jai.tomato_live.service;

import com.jai.tomato_live.model.Order;
import com.jai.tomato_live.model.OrderStatus;
import com.jai.tomato_live.repository.OrderRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class DispatchWorker {
    private final OrderRepository orderRepository;
    private final StringRedisTemplate stringRedisTemplate;

    public DispatchWorker(OrderRepository orderRepository, StringRedisTemplate stringRedisTemplate) {
        this.orderRepository = orderRepository;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Scheduled(fixedDelay = 1000)
    public void tick(){
        String orderId = stringRedisTemplate.opsForList().rightPop("dispatch:queue");
        if(orderId==null){
            return;
        }
        Optional<Order> found = orderRepository.findById(orderId);
        if(found.isEmpty() || found.get().getStatus()!= OrderStatus.READY){
            return;
        }
        Order order = found.get();
        System.out.println("dispatching " + order.getId());
    }
}
