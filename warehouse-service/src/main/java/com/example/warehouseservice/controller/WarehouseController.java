package com.example.warehouseservice.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/warehouse")
public class WarehouseController {

    private static final Map<String, Integer> CENTRAL_STOCK = Map.of(
            "PARA500", 1200,
            "AMOX500", 800,
            "VITC1000", 1500
    );

    @GetMapping("/stock/{medicineCode}")
    public Map<String, Object> checkCentralStock(
            @PathVariable String medicineCode,
            @RequestParam(defaultValue = "0") long delayMs) throws InterruptedException {
        if (delayMs > 0) {
            Thread.sleep(delayMs);
        }
        String code = medicineCode.toUpperCase();
        int quantity = CENTRAL_STOCK.getOrDefault(code, 500);
        return Map.of(
                "medicineCode", code,
                "centralQuantity", quantity,
                "source", "CENTRAL_WAREHOUSE",
                "status", "AVAILABLE"
        );
    }
}
