package com.jai.tomato_live.service;

import com.jai.tomato_live.dto.OfferItem;
import com.jai.tomato_live.dto.OffersResponse;
import com.jai.tomato_live.model.Offer;
import com.jai.tomato_live.model.OfferStatus;
import com.jai.tomato_live.repository.OfferRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class OfferService {
    private final OfferRepository offerRepository;

    public OfferService(OfferRepository offerRepository) {
        this.offerRepository = offerRepository;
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
}
