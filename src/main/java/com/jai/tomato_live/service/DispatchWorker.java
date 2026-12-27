package com.jai.tomato_live.service;

import com.jai.tomato_live.model.*;
import com.jai.tomato_live.repository.OfferRepository;
import com.jai.tomato_live.repository.OrderRepository;
import com.jai.tomato_live.repository.RestaurantRepository;
import com.jai.tomato_live.repository.RiderRepository;
import com.mongodb.client.result.UpdateResult;
import org.springframework.data.geo.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.data.redis.connection.RedisGeoCommands;

import java.util.List;
import java.util.Optional;

@Component
public class DispatchWorker {
    private final OrderRepository orderRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final RestaurantRepository restaurantRepository;
    private final RiderService riderService;
    private final RiderRepository riderRepository;
    private final OfferRepository offerRepository;
    private final MongoTemplate mongoTemplate;


    public DispatchWorker(OrderRepository orderRepository, StringRedisTemplate stringRedisTemplate, RestaurantRepository restaurantRepository , RiderService riderService, RiderRepository riderRepository, OfferRepository offerRepository, MongoTemplate mongoTemplate) {
        this.orderRepository = orderRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.restaurantRepository = restaurantRepository;
        this.riderService = riderService;
        this.riderRepository = riderRepository;
        this.offerRepository = offerRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @Scheduled(fixedDelay = 1000)
    public void tick(){
        for(int i = 0 ; i < 20 ; i++){
            if(!dispatchOne()){
                break;
            }
        }
    }

    private boolean dispatchOne(){
        String orderId = stringRedisTemplate.opsForList().rightPop("dispatch:queue");
        if(orderId==null){
            return false;
        }
        Optional<Order> found = orderRepository.findById(orderId);
        if(found.isEmpty() || found.get().getStatus()!= OrderStatus.READY){
            return true;
        }
        Order order = found.get();
//        System.out.println("dispatching " + order.getId());
        Restaurant restaurant = restaurantRepository.findById(order.getRestaurantId()).orElse(null);
        if (restaurant == null){
            return true;
        }
        GeoResults<RedisGeoCommands.GeoLocation<String>> nearby = stringRedisTemplate.opsForGeo().search(
                "riders:geo",
                GeoReference.fromCoordinate(restaurant.getLng() , restaurant.getLat()),
                new Distance(5 , Metrics.KILOMETERS),

                RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().sortAscending().limit(50)
        );
        Rider chosen = null;
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : nearby){
            String riderId = result.getContent().getName();
            if(!riderService.isOnline(riderId)){
                continue;
            }
            if(offerRepository.existsByOrderIdAndRiderId(orderId , riderId)){
                continue;
            }
            Rider rider = riderRepository.findById(riderId).orElse(null);
            if(rider==null){
                continue;
            }
            if(rider.getActiveOrders()>=rider.getCapacity()){
                continue;
            }
            chosen = rider;
            break;
        }
        if(chosen==null){
            stringRedisTemplate.opsForList().leftPush("dispatch:queue" , orderId);
            return false;
        }
        Offer offer = new Offer(orderId , chosen.getId() , (System.currentTimeMillis()+30_000));
        offerRepository.save(offer);
        return true;
    }

    @Scheduled(fixedDelay = 1000)
    public void expireOffers(){
        long now = System.currentTimeMillis();
        List<Offer> old = offerRepository.findByStatusAndExpiresAtLessThan(OfferStatus.PENDING , now);
        for (Offer offer : old){
            Query query = new Query(Criteria.where("_id").is(offer.getId())
                    .and("status").is(OfferStatus.PENDING)
            );
            Update update = new Update().set("status" , OfferStatus.EXPIRED);
            UpdateResult updateResult = mongoTemplate.updateFirst(query , update , Offer.class);
            if(updateResult.getModifiedCount()==1){
                stringRedisTemplate.opsForList().leftPush("dispatch:queue" , offer.getOrderId());
            }
        }
    }
}
