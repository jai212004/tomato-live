package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.ActorToken;
import com.jai.tomato_live.dto.EvalActorsRequest;
import com.jai.tomato_live.dto.EvalActorsResponse;
import com.jai.tomato_live.dto.RiderToken;
import com.jai.tomato_live.model.Restaurant;
import com.jai.tomato_live.model.Rider;
import com.jai.tomato_live.model.Role;
import com.jai.tomato_live.model.User;
import com.jai.tomato_live.repository.RestaurantRepository;
import com.jai.tomato_live.repository.RiderRepository;
import com.jai.tomato_live.repository.UserRepository;
import com.jai.tomato_live.security.JwtService;
import jakarta.websocket.PongMessage;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class EvalService {
    private final UserRepository userRepository;
    private final RiderRepository riderRepository;
    private final RestaurantRepository restaurantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RiderService riderService;
    private final StringRedisTemplate stringRedisTemplate;

    public EvalService(UserRepository userRepository, RiderRepository riderRepository, RestaurantRepository restaurantRepository, PasswordEncoder passwordEncoder, JwtService jwtService, RiderService riderService, StringRedisTemplate stringRedisTemplate) {
        this.userRepository = userRepository;
        this.riderRepository = riderRepository;
        this.restaurantRepository = restaurantRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.riderService = riderService;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public EvalActorsResponse createActors(EvalActorsRequest request){
        String encoded = passwordEncoder.encode(UUID.randomUUID().toString());
        List<RiderToken> riders = new ArrayList<>();
        for (int i = 0 ; i < request.riders() ; i++){
            User user = createUser(Role.RIDER , encoded);
            riders.add(new RiderToken(user.getId() , jwtService.generateToken(user), request.riderCapacity()));
            riderRepository.save(new Rider(user.getId() , request.riderCapacity()));
            riderService.updateLocation(user.getId() , request.near().lat() , request.near().lng());
        }
        List<ActorToken> customers = new ArrayList<>();
        for (int i = 0 ; i < request.customers() ; i++){
            User user = createUser(Role.CUSTOMER , encoded);
            customers.add(new ActorToken(user.getId() , jwtService.generateToken(user)));
        }
        List<ActorToken> restaurants = new ArrayList<>();
        for (int i = 0 ; i < request.restaurants() ; i++){
            User user = createUser(Role.RESTAURANT , encoded);
            restaurants.add(new ActorToken(user.getId(), jwtService.generateToken(user)));
            restaurantRepository.save(new Restaurant(user.getId() , "Eval restaurant" , request.near().lat() , request.near().lng()));
        }
        return new EvalActorsResponse(riders , restaurants , customers);
    }

    private User createUser(Role role , String encodedPassword){
        String email = role.name().toLowerCase() + "-" + UUID.randomUUID() + "@eval.test";
        User user = new User("Eval " + role , email , encodedPassword , role);
        return userRepository.save(user);
    }
}
