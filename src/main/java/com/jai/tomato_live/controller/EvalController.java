package com.jai.tomato_live.controller;

import com.jai.tomato_live.dto.EvalActorsRequest;
import com.jai.tomato_live.dto.EvalActorsResponse;
import com.jai.tomato_live.service.EvalService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/eval")
public class EvalController {
    private final EvalService evalService;
    private final boolean evalEnabled;

    public EvalController(EvalService evalService, @Value("${eval.enabled}") boolean evalEnabled) {
        this.evalService = evalService;
        this.evalEnabled = evalEnabled;
    }

    @PostMapping("/actors")
    public ResponseEntity<EvalActorsResponse> createActors(@RequestBody EvalActorsRequest request){
        if(!evalEnabled){
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(evalService.createActors(request));
    }
}
