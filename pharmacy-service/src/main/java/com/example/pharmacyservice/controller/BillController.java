package com.example.pharmacyservice.controller;

import com.example.pharmacyservice.dto.BillRequest;
import com.example.pharmacyservice.entity.Bill;
import com.example.pharmacyservice.service.BillService;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Bài 2 & Bài 5:
 * - @RefreshScope giúp cập nhật nóng pharmacy.vat-rate từ Git sau khi gọi POST /actuator/refresh.
 * - POST /api/v1/bill: tính tiền hóa đơn (tổng tiền thuốc + % VAT) và xuất hóa đơn điện tử với Retry + RateLimiter.
 */
@RestController
@RefreshScope
@RequestMapping("/api/v1/bill")
public class BillController {

    private final BillService billService;

    @Value("${pharmacy.vat-rate:8}")
    private double vatRate;

    public BillController(BillService billService) {
        this.billService = billService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createBill(@RequestBody BillRequest request) {
        return billService.createBillAndIssueEInvoice(request, vatRate);
    }

    @GetMapping
    public List<Bill> getAllBills() {
        return billService.getAllBills();
    }
}
