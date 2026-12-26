package com.jai.tomato_live.repository;

import com.jai.tomato_live.model.Rider;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RiderRepository extends MongoRepository<Rider, String> {
}
