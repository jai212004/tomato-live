package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.ActorToken;
import com.jai.tomato_live.dto.EvalActorsRequest;
import com.jai.tomato_live.dto.EvalActorsResponse;
import com.jai.tomato_live.dto.RiderToken;
import com.jai.tomato_live.model.Role;
import com.jai.tomato_live.model.User;
import com.jai.tomato_live.repository.RestaurantRepository;
import com.jai.tomato_live.repository.RiderRepository;
import com.jai.tomato_live.repository.UserRepository;
import com.jai.tomato_live.security.JwtService;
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

    public EvalService(UserRepository userRepository, RiderRepository riderRepository, RestaurantRepository restaurantRepository, PasswordEncoder passwordEncoder, JwtService jwtService, RiderService riderService) {
        this.userRepository = userRepository;
        this.riderRepository = riderRepository;
        this.restaurantRepository = restaurantRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.riderService = riderService;
    }

    public EvalActorsResponse createActors(EvalActorsRequest request){
        String encoded = passwordEncoder.encode(UUID.randomUUID().toString());
        List<RiderToken> riders = new ArrayList<>();
        for (int i = 0 ; i < request.riders() ; i++){
            User user = createUser(Role.RIDER , encoded);
            riders.add(new RiderToken(user.getId() , jwtService.generateToken(user), request.riderCapacity()));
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
        }
        return new EvalActorsResponse(riders , restaurants , customers);
    }

    private User createUser(Role role , String encodedPassword){
        String email = role.name().toLowerCase() + "-" + UUID.randomUUID() + "@eval.test";
        User user = new User("Eval " + role , email , encodedPassword , role);
        return userRepository.save(user);
    }
}
