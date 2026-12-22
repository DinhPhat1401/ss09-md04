package com.example.pharmacyservice.service;

import com.example.pharmacyservice.entity.Medicine;
import com.example.pharmacyservice.repository.MedicineRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WarehouseClientService {

    private static final Logger log = LoggerFactory.getLogger(WarehouseClientService.class);

    private final RestTemplate restTemplate;
    private final MedicineRepository medicineRepository;

    @Value("${service.warehouse.url:http://localhost:8082}")
    private String warehouseUrl;

    public WarehouseClientService(RestTemplate restTemplate, MedicineRepository medicineRepository) {
        this.restTemplate = restTemplate;
        this.medicineRepository = medicineRepository;
    }

    /**
     * Bài 3 & Bài 4: Kiểm tra tồn kho từ warehouse-service (Kho tổng)
     * với @CircuitBreaker(name = "warehouseCB", fallbackMethod = "checkWarehouseFallback").
     */
    @CircuitBreaker(name = "warehouseCB", fallbackMethod = "checkWarehouseFallback")
    public ResponseEntity<Map<String, Object>> checkWarehouseStock(String medicineCode) {
        log.info("Đang gọi warehouse-service kiểm tra hàng tồn mã thuốc={}", medicineCode);
        String url = warehouseUrl + "/api/v1/warehouse/stock/" + medicineCode;
        Map<?, ?> response = restTemplate.getForObject(url, Map.class);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", 200);
        result.put("message", "Kiểm tra tồn kho tổng thành công");
        result.put("data", response);
        return ResponseEntity.ok(result);
    }

    /**
     * Bài 4: Fallback trả về thông báo hướng dẫn và dữ liệu tồn kho cục bộ để tiếp tục bán hàng.
     */
    public ResponseEntity<Map<String, Object>> checkWarehouseFallback(String medicineCode, Exception e) {
        log.warn("Kích hoạt checkWarehouseFallback cho mã thuốc={}. Lý do: {}", medicineCode, e.getMessage());

        Optional<Medicine> localMedicine = medicineRepository.findByCodeIgnoreCase(medicineCode);
        Map<String, Object> localData = new LinkedHashMap<>();
        if (localMedicine.isPresent()) {
            Medicine m = localMedicine.get();
            localData.put("medicineCode", m.getCode());
            localData.put("medicineName", m.getName());
            localData.put("localQuantity", m.getLocalQuantity());
            localData.put("price", m.getPrice());
            localData.put("source", "LOCAL_PHARMACY_DB");
        } else {
            localData.put("medicineCode", medicineCode.toUpperCase());
            localData.put("localQuantity", 50);
            localData.put("source", "LOCAL_DEFAULT_STOCK");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", 200);
        result.put("message", "Không thể kết nối kho tổng. Hệ thống sẽ sử dụng dữ liệu tồn kho cục bộ để tiếp tục giao dịch");
        result.put("data", localData);
        return ResponseEntity.ok(result);
    }
}
