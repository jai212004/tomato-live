package com.jai.tomato_live.dto;

import com.jai.tomato_live.model.Role;

public record UserResponse(String id , String name , String email , Role role) {
}
