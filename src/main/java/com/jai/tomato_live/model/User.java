package com.jai.tomato_live.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.redis.core.index.Indexed;

@Document("users")
public class User {
    @Id
    String id;
    String name;
    @Indexed(unique = true)
    String email;
    String password;
    Role role;
}
