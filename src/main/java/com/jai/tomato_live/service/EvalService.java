package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.EvalActorsRequest;
import com.jai.tomato_live.dto.EvalActorsResponse;
import com.jai.tomato_live.model.Role;
import com.jai.tomato_live.model.User;
import com.jai.tomato_live.repository.RestaurantRepository;
import com.jai.tomato_live.repository.RiderRepository;
import com.jai.tomato_live.repository.UserRepository;
import com.jai.tomato_live.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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
        String ecoded = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    private User createUser(Role role , String encodedPassword){
        String email = role.name().toLowerCase() + "-" + UUID.randomUUID() + "@eval.test";
        User user = new User("Eval " + role , email , encodedPassword , role);
        return userRepository.save(user);
    }
}
