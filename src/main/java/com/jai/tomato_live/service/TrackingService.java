package com.jai.tomato_live.service;

import com.jai.tomato_live.model.Order;
import com.jai.tomato_live.model.OrderStatus;
import com.jai.tomato_live.model.Restaurant;
import com.jai.tomato_live.repository.OrderRepository;
import com.jai.tomato_live.repository.RestaurantRepository;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Keeps one list of open SSE connections per order, and pushes updates to them.
@Service
public class TrackingService {
    private static final double RIDER_SPEED_MPS = 20_000.0 / 3600.0; // 20 km/h in metres per second

    private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final StringRedisTemplate redis;

    public TrackingService(OrderRepository orderRepository, RestaurantRepository restaurantRepository, StringRedisTemplate redis) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.redis = redis;
    }

    // Customer opens GET /api/orders/{id}/track: register the connection and send the current state at once.
    public SseEmitter subscribe(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NoSuchElementException("order not found"));
        SseEmitter emitter = new SseEmitter(0L); // 0 = no timeout, stays open
        emitters.computeIfAbsent(orderId, k -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(orderId, emitter));
        emitter.onTimeout(() -> remove(orderId, emitter));
        emitter.onError(e -> remove(orderId, emitter));
        sendTo(emitter, orderId, buildEvent(order, riderPosition(order.getRiderId())));
        return emitter;
    }

    // Called on every rider location ping: update every live order that rider carries.
    public void onRiderLocation(String riderId, double lat, double lng) {
        List<Order> orders = orderRepository.findByRiderIdAndStatusIn(riderId, List.of(OrderStatus.READY, OrderStatus.PICKED_UP));
        for (Order order : orders) {
            if (emitters.containsKey(order.getId())) {
                broadcast(order.getId(), buildEvent(order, new Point(lng, lat)));
            }
        }
    }

    // Called on every status change.
    public void onStatusChange(Order order) {
        if (!emitters.containsKey(order.getId())) {
            return;
        }
        broadcast(order.getId(), buildEvent(order, riderPosition(order.getRiderId())));
        if (order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.CANCELLED) {
            List<SseEmitter> list = emitters.remove(order.getId());
            if (list != null) {
                list.forEach(SseEmitter::complete);
            }
        }
    }

    private Map<String, Object> buildEvent(Order order, Point riderPoint) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("order_id", order.getId());
        event.put("status", order.getStatus());
        event.put("rider_id", order.getRiderId());
        if (riderPoint != null) {
            event.put("rider_lat", riderPoint.getY());
            event.put("rider_lng", riderPoint.getX());
            // ETA to the pickup point while the rider is on the way to the restaurant
            if (order.getStatus() == OrderStatus.READY) {
                Restaurant restaurant = restaurantRepository.findById(order.getRestaurantId()).orElse(null);
                if (restaurant != null) {
                    double metres = distanceMetres(riderPoint.getY(), riderPoint.getX(), restaurant.getLat(), restaurant.getLng());
                    event.put("eta_seconds", Math.round(metres / RIDER_SPEED_MPS));
                }
            }
        }
        event.put("sent_at", System.currentTimeMillis());
        return event;
    }

    private Point riderPosition(String riderId) {
        if (riderId == null) {
            return null;
        }
        List<Point> positions = redis.opsForGeo().position("riders:geo", riderId);
        if (positions == null || positions.isEmpty()) {
            return null;
        }
        return positions.get(0);
    }

    private void broadcast(String orderId, Map<String, Object> event) {
        List<SseEmitter> list = emitters.get(orderId);
        if (list == null) {
            return;
        }
        for (SseEmitter emitter : list) {
            sendTo(emitter, orderId, event);
        }
    }

    private void sendTo(SseEmitter emitter, String orderId, Map<String, Object> event) {
        try {
            emitter.send(SseEmitter.event().name("update").data(event));
        } catch (IOException | IllegalStateException e) {
            remove(orderId, emitter);
        }
    }

    private void remove(String orderId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(orderId);
        if (list != null) {
            list.remove(emitter);
        }
    }

    // Haversine: distance between two lat/lng points on the earth, in metres
    private double distanceMetres(double lat1, double lng1, double lat2, double lng2) {
        double r = 6_371_000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
