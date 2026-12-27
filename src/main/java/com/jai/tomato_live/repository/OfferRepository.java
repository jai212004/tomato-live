package com.jai.tomato_live.repository;

import com.jai.tomato_live.model.Offer;
import com.jai.tomato_live.model.OfferStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OfferRepository extends MongoRepository<Offer, String> {
    List<Offer> findByRiderIdAndStatus(String riderId , OfferStatus status);
    List<Offer> findByStatusAndExpiresAtLessThan(OfferStatus status , long now);
    boolean existsByOrderIdAndRiderId(String orderId , String riderId);
}
