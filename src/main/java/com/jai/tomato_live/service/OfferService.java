package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.OfferItem;
import com.jai.tomato_live.dto.OffersResponse;
import com.jai.tomato_live.model.Offer;
import com.jai.tomato_live.model.OfferStatus;
import com.jai.tomato_live.repository.OfferRepository;
import com.mongodb.client.result.UpdateResult;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

@Service
public class OfferService {
    private final OfferRepository offerRepository;
    private final MongoTemplate mongoTemplate;

    public OfferService(OfferRepository offerRepository, MongoTemplate mongoTemplate) {
        this.offerRepository = offerRepository;
        this.mongoTemplate = mongoTemplate;
    }
    public OffersResponse getPendingOffers(String riderId){
        List<Offer> ls = offerRepository.findByRiderIdAndStatus(riderId , OfferStatus.PENDING);
        long now = System.currentTimeMillis();
        List<OfferItem> items = new ArrayList<>();
        for(Offer o : ls){
            if(o.getExpiresAt() < now){
                continue;
            }
            items.add(new OfferItem(o.getId() , o.getOrderId()));
        }
        OffersResponse offersResponse = new OffersResponse(items);
        return offersResponse;
    }
    public void accept(String offerId , String riderId){
        long now = System.currentTimeMillis();
        Query query = new Query(Criteria.where("_id").is(offerId)
                .and("riderId").is(riderId)
                .and("status").is(OfferStatus.PENDING)
                .and("expiresAt").gt(now)
        );
        Update update = new Update().set("status" , OfferStatus.ACCEPTED);
        UpdateResult result = mongoTemplate.updateFirst(query , update , Offer.class);
        if(result.getModifiedCount()==0){
            throw new IllegalStateException("offer is no longer available");
        }
    }
}
