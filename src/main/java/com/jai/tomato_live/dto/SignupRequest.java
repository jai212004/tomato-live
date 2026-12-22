package com.jai.tomato_live.dto;

import com.jai.tomato_live.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignupRequest(@NotBlank String name, @NotBlank @Email String email,
        @NotBlank @Size(min = 8) String password ,
        @NotNull Role role){}
