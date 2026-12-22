package com.example.einvoiceservice.controller;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/einvoice")
public class EInvoiceController {

    @PostMapping("/issue")
    public Map<String, Object> issueEInvoice(@RequestBody Map<String, Object> payload) {
        return Map.of(
                "eInvoiceCode", "HD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                "status", "ISSUED",
                "issuedAt", LocalDateTime.now().toString(),
                "billId", payload.getOrDefault("billId", 0)
        );
    }
}
