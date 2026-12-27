package com.jai.tomato_live.repository;

import com.jai.tomato_live.model.PaymentEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PaymentEventRepository extends MongoRepository<PaymentEvent, String> {
}
