package com.example.insuranceservice.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/insurance")
public class InsuranceController {

    /**
     * Mô phỏng server bảo hiểm phản hồi chậm (mặc định 4000ms > 3s timeout của Bài 6).
     * Có thể truyền ?delayMs=500 để test xác thực thành công hoặc ?delayMs=2000 để test khi đổi timeout 3s -> 1s.
     */
    @GetMapping("/verify/{cardNumber}")
    public Map<String, Object> verifyCard(
            @PathVariable String cardNumber,
            @RequestParam(defaultValue = "4000") long delayMs) throws InterruptedException {
        if (delayMs > 0) {
            Thread.sleep(delayMs);
        }
        return Map.of(
                "cardNumber", cardNumber,
                "valid", true,
                "discountPercent", 20.0,
                "provider", "BHYT Quoc Gia"
        );
    }
}
