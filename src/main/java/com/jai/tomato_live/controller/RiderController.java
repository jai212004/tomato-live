package com.jai.tomato_live.controller;

import com.jai.tomato_live.dto.LocationRequest;
import com.jai.tomato_live.dto.OffersResponse;
import com.jai.tomato_live.service.OfferService;
import com.jai.tomato_live.service.RiderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/riders")
public class RiderController {
    private final RiderService riderService;
    private final OfferService offerService;

    public RiderController(RiderService riderService, OfferService offerService) {
        this.riderService = riderService;
        this.offerService = offerService;
    }

    @PostMapping("/{id}/location")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateLocation(@PathVariable String id , @Valid @RequestBody LocationRequest request , Authentication authentication){
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        if(!role.equals("ROLE_RIDER") || !authentication.getName().equals(id)){
            throw new AccessDeniedException("you can only update your own location");
        }
        riderService.updateLocation(id , request.lat() , request.lng());
    }

    @GetMapping("/{id}/offers")
    public OffersResponse getOffers(@PathVariable String id , Authentication authentication){
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        if(!role.equals("ROLE_RIDER") || !authentication.getName().equals(id)){
            throw new AccessDeniedException("you dont have permission to view offers");
        }
        return offerService.getPendingOffers(id);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/{id}/offers/{offerId}/accept")
    public void acceptOffer(@PathVariable String id , @PathVariable String offerId , Authentication authentication){
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        String idOfRider = authentication.getName();
        if(!role.equals("ROLE_RIDER") || !idOfRider.equals(id)){
            throw new AccessDeniedException("you can only accept your own offers");
        }
        offerService.accept(offerId , id);
    }
}
