package com.jai.tomato_live.service;

import com.jai.tomato_live.model.Order;
import com.jai.tomato_live.model.PaymentEvent;
import com.jai.tomato_live.repository.OrderRepository;
import com.jai.tomato_live.repository.PaymentEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.NoSuchElementException;

@Service
public class PaymentService {
    private static final long MAX_AGE_SECONDS = 300; // signatures older than 5 minutes are replays

    private final OrderRepository orderRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final ObjectMapper objectMapper;
    private final String secret;

    public PaymentService(OrderRepository orderRepository, PaymentEventRepository paymentEventRepository,
                          ObjectMapper objectMapper, @Value("${payment.webhook.secret}") String secret) {
        this.orderRepository = orderRepository;
        this.paymentEventRepository = paymentEventRepository;
        this.objectMapper = objectMapper;
        this.secret = secret;
    }

    // Returns "processed", "duplicate" or "ignored".
    public String handleWebhook(String rawBody, String signatureHeader) {
        verifySignature(rawBody, signatureHeader);

        JsonNode root = objectMapper.readTree(rawBody);
        String eventId = root.path("id").asText("");
        String type = root.path("type").asText("");
        String orderId = root.path("data").path("order_id").asText("");
        double amount = root.path("data").path("amount").asDouble(0);
        if (eventId.isBlank() || orderId.isBlank()) {
            throw new IllegalArgumentException("event id and data.order_id are required");
        }
        if (!type.equals("payment.succeeded")) {
            return "ignored";
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NoSuchElementException("order not found"));

        // Idempotency: the event id is the _id, so the same event can be saved only once.
        if (paymentEventRepository.existsById(eventId)) {
            return "duplicate";
        }
        try {
            paymentEventRepository.insert(new PaymentEvent(eventId, orderId, amount, System.currentTimeMillis()));
        } catch (DuplicateKeyException e) {
            return "duplicate";
        }
        order.setPaid(true);
        orderRepository.save(order);
        return "processed";
    }

    // Header looks like: t=1700000000,v1=<hex HMAC-SHA256(secret, "<t>.<raw body>")>
    private void verifySignature(String rawBody, String header) {
        if (header == null || header.isBlank()) {
            throw new BadCredentialsException("missing X-Signature");
        }
        String t = null;
        String v1 = null;
        for (String part : header.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length != 2) continue;
            if (kv[0].equals("t")) t = kv[1];
            if (kv[0].equals("v1")) v1 = kv[1];
        }
        if (t == null || v1 == null) {
            throw new BadCredentialsException("bad X-Signature format");
        }
        long timestamp;
        try {
            timestamp = Long.parseLong(t);
        } catch (NumberFormatException e) {
            throw new BadCredentialsException("bad signature timestamp");
        }
        long now = System.currentTimeMillis() / 1000;
        if (Math.abs(now - timestamp) > MAX_AGE_SECONDS) {
            throw new BadCredentialsException("signature too old");
        }
        String expected = hmacHex(t + "." + rawBody);
        // constant-time compare, so the time taken leaks nothing
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), v1.toLowerCase().getBytes(StandardCharsets.UTF_8))) {
            throw new BadCredentialsException("invalid signature");
        }
    }

    private String hmacHex(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("could not compute signature");
        }
    }
}
