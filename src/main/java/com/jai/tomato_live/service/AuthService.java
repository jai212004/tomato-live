package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.LoginRequest;
import com.jai.tomato_live.dto.LoginResponse;
import com.jai.tomato_live.dto.SignupRequest;
import com.jai.tomato_live.dto.UserResponse;
import com.jai.tomato_live.model.Role;
import com.jai.tomato_live.model.User;
import com.jai.tomato_live.repository.UserRepository;
import com.jai.tomato_live.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public UserResponse signup(SignupRequest request) {
        if (request.role().equals(Role.ADMIN)){
            throw new IllegalArgumentException("cannot signup as an admin");
        }
        if (userRepository.findByEmail(request.email()).isPresent()){
            throw new IllegalStateException("email is already in use");
        }
        User user = new User(request.name() , request.email() , passwordEncoder.encode(request.password()) , request.role());
        User saved = userRepository.save(user);
        return new UserResponse(saved.getId() , saved.getName() , saved.getEmail(), saved.getRole());
    }

    public LoginResponse login(LoginRequest request){
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("invalid email or password"));

        if(!passwordEncoder.matches(request.password(), user.getPassword())){
            throw new BadCredentialsException("invalid email or password");
        }

        return new LoginResponse(jwtService.generateToken(user));
    }
}
