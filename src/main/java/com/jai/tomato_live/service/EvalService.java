package com.jai.tomato_live.service;

import com.jai.tomato_live.repository.RestaurantRepository;
import com.jai.tomato_live.repository.RiderRepository;
import com.jai.tomato_live.repository.UserRepository;
import com.jai.tomato_live.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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
}
