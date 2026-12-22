package com.example.pharmacyservice.service;

import com.example.pharmacyservice.dto.BillRequest;
import com.example.pharmacyservice.entity.Bill;
import com.example.pharmacyservice.repository.BillRepository;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class BillService {

    private static final Logger log = LoggerFactory.getLogger(BillService.class);

    private final BillRepository billRepository;
    private final RestTemplate restTemplate;

    @Value("${service.einvoice.url:http://localhost:8083}")
    private String eInvoiceUrl;

    public BillService(BillRepository billRepository, RestTemplate restTemplate) {
        this.billRepository = billRepository;
        this.restTemplate = restTemplate;
    }

    public List<Bill> getAllBills() {
        return billRepository.findAll();
    }

    /**
     * Bài 2 & Bài 5:
     * - Tính tiền hóa đơn: tổng tiền thuốc + % thuế VAT (lấy động qua @RefreshScope).
     * - 2 lớp bảo vệ cho xuất hóa đơn điện tử (cấu hình lấy từ Config Server):
     *   1. RateLimiter (tối đa 5 hóa đơn / 10 giây)
     *   2. Retry (tự động gửi lại 3 lần nếu lỗi kết nối, mỗi lần cách nhau 2 giây)
     *   3. Fallback trả về nhanh thay vì treo hệ thống.
     */
    @RateLimiter(name = "invoiceRateLimit", fallbackMethod = "invoiceRateLimitFallback")
    @Retry(name = "invoiceRetry", fallbackMethod = "invoiceRetryFallback")
    public ResponseEntity<Map<String, Object>> createBillAndIssueEInvoice(BillRequest request, double vatRate) {
        double medicineTotal = request.getMedicineTotal();
        double vatAmount = medicineTotal * (vatRate / 100.0);
        double finalTotal = medicineTotal + vatAmount;

        log.info("Đang xuất hóa đơn điện tử cho khách hàng={} (VAT={}%, tổng={})",
                request.getCustomerName(), vatRate, finalTotal);

        Map<String, Object> payload = Map.of(
                "customerName", request.getCustomerName() != null ? request.getCustomerName() : "Khách lẻ",
                "finalTotal", finalTotal
        );

        Map<?, ?> eInvoiceResp = restTemplate.postForObject(
                eInvoiceUrl + "/api/v1/einvoice/issue",
                payload,
                Map.class
        );

        String eInvoiceCode = eInvoiceResp != null && eInvoiceResp.get("eInvoiceCode") != null
                ? eInvoiceResp.get("eInvoiceCode").toString()
                : "HD-SYNCED";

        Bill bill = new Bill(
                request.getCustomerName(),
                medicineTotal,
                vatRate,
                vatAmount,
                finalTotal,
                eInvoiceCode,
                "ISSUED"
        );
        Bill saved = billRepository.save(bill);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", 200);
        result.put("message", "Tính tiền và xuất hóa đơn điện tử thành công");
        result.put("bill", saved);
        return ResponseEntity.ok(result);
    }

    public ResponseEntity<Map<String, Object>> invoiceRateLimitFallback(
            BillRequest request, double vatRate, RequestNotPermitted e) {
        log.warn("RateLimiter 'invoiceRateLimit' đã chặn yêu cầu xuất hóa đơn quá nhanh: {}", e.getMessage());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", 429);
        result.put("message", "Máy bán thuốc đã vượt quá giới hạn 5 hóa đơn trong 10 giây. Vui lòng thử lại sau.");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(result);
    }

    public ResponseEntity<Map<String, Object>> invoiceRetryFallback(
            BillRequest request, double vatRate, Exception e) {
        log.warn("Xuất hóa đơn điện tử thất bại sau 3 lần thử lại. Lưu tạm hóa đơn cục bộ. Lỗi: {}", e.getMessage());
        double medicineTotal = request.getMedicineTotal();
        double vatAmount = medicineTotal * (vatRate / 100.0);
        double finalTotal = medicineTotal + vatAmount;

        Bill pendingBill = new Bill(
                request.getCustomerName(),
                medicineTotal,
                vatRate,
                vatAmount,
                finalTotal,
                null,
                "PENDING_EINVOICE"
        );
        Bill saved = billRepository.save(pendingBill);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", 200);
        result.put("message", "Hệ thống hóa đơn điện tử tạm thời không phản hồi sau 3 lần thử lại. Hóa đơn đã được lưu cục bộ (PENDING_EINVOICE) để đồng bộ sau.");
        result.put("bill", saved);
        return ResponseEntity.ok(result);
    }
}
