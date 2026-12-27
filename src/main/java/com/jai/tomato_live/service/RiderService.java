package com.jai.tomato_live.service;

import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.sql.Time;

@Service
public class RiderService {
    private final StringRedisTemplate redis;
    private final TrackingService trackingService;

    public RiderService(StringRedisTemplate redis, TrackingService trackingService) {
        this.redis = redis;
        this.trackingService = trackingService;
    }

    public void updateLocation(String riderId , double lat , double lng){
        redis.opsForGeo().add("riders:geo" , new Point(lng , lat) , riderId);
        redis.opsForValue().set("rider:lastseen:" + riderId , String.valueOf(System.currentTimeMillis()));
        trackingService.onRiderLocation(riderId , lat , lng);
    }

    public boolean isOnline(String riderid){
        String lasttime = redis.opsForValue().get("rider:lastseen:" + riderid);
        if(lasttime==null){
            return false;
        }
        long silentTime = System.currentTimeMillis() - Long.parseLong(lasttime);
        if(silentTime<=60000){
            return true;
        }else{
            return false;
        }
    }
}
