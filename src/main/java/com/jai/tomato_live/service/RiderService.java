package com.jai.tomato_live.service;

import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.sql.Time;

@Service
public class RiderService {
    private final StringRedisTemplate redis;

    public RiderService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void updateLocation(String riderId , double lat , double lng){
        redis.opsForGeo().add("riders:geo" , new Point(lng , lat) , riderId);
        redis.opsForValue().set("rider:lastseen:" + riderId , String.valueOf(System.currentTimeMillis()));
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
