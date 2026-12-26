package com.jai.tomato_live.controller;

import com.jai.tomato_live.dto.LocationRequest;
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

    public RiderController(RiderService riderService) {
        this.riderService = riderService;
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
}
