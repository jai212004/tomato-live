package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.OfferItem;
import com.jai.tomato_live.dto.OffersResponse;
import com.jai.tomato_live.model.*;
import com.jai.tomato_live.repository.OfferRepository;
import com.mongodb.client.result.UpdateResult;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.ComparisonOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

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
        Query query0 = new Query(Criteria.where("_id").is(riderId)
                .andOperator(Criteria.expr(ComparisonOperators.valueOf("activeOrders").lessThan("capacity"))));
        Update riderUpdate = new Update().inc("activeOrders" , 1);
        UpdateResult updateResult = mongoTemplate.updateFirst(query0 , riderUpdate , Rider.class);
        if(updateResult.getModifiedCount()==0){
            throw new IllegalStateException("no free capacity");
        }
        Query query1 = new Query(Criteria.where("_id").is(offerId)
                .and("riderId").is(riderId)
                .and("status").is(OfferStatus.PENDING)
                .and("expiresAt").gt(now)
        );
        Update update = new Update().set("status" , OfferStatus.ACCEPTED);
        UpdateResult result = mongoTemplate.updateFirst(query1 , update , Offer.class);
        if(result.getModifiedCount()==0){
            mongoTemplate.updateFirst(new Query(Criteria.where("_id").is(riderId))
                    ,new Update().inc("activeOrders" , -1), Rider.class);
            throw new IllegalStateException("offer is no longer available");
        }
        Offer offer = offerRepository.findById(offerId).orElseThrow();
        Query query2 = new Query(Criteria.where("_id").is(offer.getOrderId())
                .and("status").is(OrderStatus.READY)
                .and("riderId").is(null)
        );
        Update update2 = new Update().set("riderId" , riderId);
        UpdateResult updateResult1 = mongoTemplate.updateFirst(query2 , update2 , Order.class);
        if(updateResult1.getModifiedCount()==0){
            Query query4 = new Query(Criteria.where("_id").is(offer.getRiderId()));
            Update update4 = new Update().inc("activeOrders" , -1);
            UpdateResult updateResult2 = mongoTemplate.updateFirst(query4 , update4 , Rider.class);
            Query query5 = new Query(Criteria.where("_id").is(offer.getId()));
            Update update5 = new Update().set("status" , OfferStatus.EXPIRED);
            UpdateResult updateResult3 = mongoTemplate.updateFirst(query5 , update5 , Offer.class);
            throw new IllegalStateException("order is no longer available");
        }
    }
}
