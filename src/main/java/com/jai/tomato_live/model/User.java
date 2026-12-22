package com.jai.tomato_live.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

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
