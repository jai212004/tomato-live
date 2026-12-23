package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.SignupRequest;
import com.jai.tomato_live.dto.UserResponse;
import com.jai.tomato_live.model.Role;
import com.jai.tomato_live.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse signup(SignupRequest request) {
        if (request.role().equals(Role.ADMIN)){
            throw new IllegalArgumentException("cannot signup as an admin");
        }
        if (userRepository.findByEmail(request.email()).isPresent()){
            throw new IllegalArgumentException("email is already in use");
        }
    }
}
