package com.jai.tomato_live.controller;

import com.jai.tomato_live.service.PaymentService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Body is read as a raw String, because the signature is over the exact bytes sent.
    @PostMapping("/webhook")
    public Map<String, String> webhook(@RequestBody String rawBody,
                                       @RequestHeader(value = "X-Signature", required = false) String signature) {
        return Map.of("result", paymentService.handleWebhook(rawBody, signature));
    }
}
