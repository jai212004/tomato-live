package com.jai.tomato_live.controller;

import com.jai.tomato_live.dto.LoginRequest;
import com.jai.tomato_live.dto.LoginResponse;
import com.jai.tomato_live.dto.SignupRequest;
import com.jai.tomato_live.dto.UserResponse;
import com.jai.tomato_live.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse signup(@Valid @RequestBody SignupRequest request){
        return authService.signup(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request){
        return authService.login(request);
    }
}
