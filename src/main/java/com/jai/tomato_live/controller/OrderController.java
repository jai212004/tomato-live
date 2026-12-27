package com.jai.tomato_live.controller;

import com.jai.tomato_live.dto.CreateOrderRequest;
import com.jai.tomato_live.dto.UpdateStatusRequest;
import com.jai.tomato_live.model.Order;
import com.jai.tomato_live.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.jai.tomato_live.service.TrackingService;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    private final TrackingService trackingService;

    public OrderController(OrderService orderService, TrackingService trackingService) {
        this.orderService = orderService;
        this.trackingService = trackingService;
    }

    // Live tracking over Server-Sent Events: status, rider position and ETA
    @GetMapping(value = "/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter track(@PathVariable String id){
        return trackingService.subscribe(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@Valid @RequestBody CreateOrderRequest request , @RequestHeader("Idempotency-Key") String idempotencyKey , Authentication authentication){
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        return orderService.create(request , authentication.getName() , idempotencyKey , role);
    }

    @GetMapping("/{id}")
    public Order getById(@PathVariable String id){
        return orderService.getById(id);
    }

    @PostMapping("/{id}/status")
    public Order updateStatus(@PathVariable String id , @Valid @RequestBody UpdateStatusRequest request , Authentication authentication){
        //System.out.println(authentication);
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        return orderService.updateStatus(id , request.status() , role);
    }
}
