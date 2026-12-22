package com.example.pharmacyservice.controller;

import com.example.pharmacyservice.dto.InsuranceVerifyRequest;
import com.example.pharmacyservice.service.InsuranceVerificationService;
import com.example.pharmacyservice.service.WarehouseClientService;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RefreshScope
@RequestMapping("/api/v1/pharmacy")
public class PharmacyController {

    private final WarehouseClientService warehouseClientService;
    private final InsuranceVerificationService insuranceVerificationService;

    @Value("${app.branch-name:Unknown Branch}")
    private String branchName;

    @Value("${app.hotline:N/A}")
    private String hotline;

    @Value("${pharmacy.vat-rate:8}")
    private double vatRate;

    public PharmacyController(
            WarehouseClientService warehouseClientService,
            InsuranceVerificationService insuranceVerificationService) {
        this.warehouseClientService = warehouseClientService;
        this.insuranceVerificationService = insuranceVerificationService;
    }

    /**
     * Bài 1: Kiểm tra thông tin chi nhánh hiệu thuốc lấy từ Config Server.
     */
    @GetMapping("/info")
    public Map<String, Object> getBranchInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("branchName", branchName);
        info.put("hotline", hotline);
        info.put("vatRate", vatRate);
        info.put("insuranceTimeoutSeconds", insuranceVerificationService.getCurrentTimeoutSeconds());
        return info;
    }

    /**
     * Bài 3 & Bài 4: Kiểm tra tồn kho từ warehouse-service (CircuitBreaker + Fallback tồn kho cục bộ).
     */
    @GetMapping("/warehouse/stock/{medicineCode}")
    public ResponseEntity<Map<String, Object>> checkStock(@PathVariable String medicineCode) {
        return warehouseClientService.checkWarehouseStock(medicineCode);
    }

    /**
     * Bài 6: Xác thực thẻ bảo hiểm (TimeLimiter động + Retry + CircuitBreaker 60% + Fallback).
     */
    @PostMapping("/insurance/verify")
    public CompletableFuture<ResponseEntity<Map<String, Object>>> verifyInsurance(
            @RequestBody InsuranceVerifyRequest request) {
        return insuranceVerificationService.verifyInsurance(request);
    }
}
