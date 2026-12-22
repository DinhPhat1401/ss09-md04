package com.example.pharmacyservice.service;

import com.example.pharmacyservice.dto.InsuranceVerifyRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RefreshScope
public class InsuranceVerificationService {

    private static final Logger log = LoggerFactory.getLogger(InsuranceVerificationService.class);

    private final RestTemplate restTemplate;
    private final TimeLimiterRegistry timeLimiterRegistry;

    @Value("${service.insurance.url:http://localhost:8084}")
    private String insuranceUrl;

    @Value("${pharmacy.insurance.timeout-seconds:3}")
    private long timeoutSeconds;

    public InsuranceVerificationService(RestTemplate restTemplate, TimeLimiterRegistry timeLimiterRegistry) {
        this.restTemplate = restTemplate;
        this.timeLimiterRegistry = timeLimiterRegistry;
    }

    /**
     * Bài 6: Khi cập nhật pharmacy.insurance.timeout-seconds (ví dụ 3 -> 1) trên Git
     * và gọi POST /actuator/refresh, bean @RefreshScope được khởi tạo lại và cập nhật ngay
     * TimeLimiter 'insuranceVerifyTimeout' mà không cần restart ứng dụng.
     */
    @PostConstruct
    public void refreshTimeLimiterConfig() {
        TimeLimiterConfig dynamicConfig = TimeLimiterConfig.custom()
                .timeoutDuration(Duration.ofSeconds(timeoutSeconds))
                .cancelRunningFuture(true)
                .build();
        timeLimiterRegistry.replace("insuranceVerifyTimeout",
                io.github.resilience4j.timelimiter.TimeLimiter.of("insuranceVerifyTimeout", dynamicConfig));
        log.info("Đã áp dụng động TimeLimiter 'insuranceVerifyTimeout' = {}s từ Config Server", timeoutSeconds);
    }

    public long getCurrentTimeoutSeconds() {
        return timeoutSeconds;
    }

    /**
     * Bài 6: Xác thực thẻ bảo hiểm kết hợp:
     * - CircuitBreaker (insuranceVerifyCB: failure-rate-threshold=60%)
     * - TimeLimiter (insuranceVerifyTimeout: mặc định 3s, điều chỉnh động từ Config Server)
     * - Retry (insuranceVerifyRetry: 3 lần, cách nhau 2s khi gặp lỗi kết nối)
     * - Fallback: trả về giá thuốc chưa chiết khấu kèm ghi chú "Xác thực bảo hiểm sau".
     */
    @CircuitBreaker(name = "insuranceVerifyCB", fallbackMethod = "insuranceFallback")
    @TimeLimiter(name = "insuranceVerifyTimeout", fallbackMethod = "insuranceFallback")
    @Retry(name = "insuranceVerifyRetry")
    public CompletableFuture<ResponseEntity<Map<String, Object>>> verifyInsurance(InsuranceVerifyRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            long delayMs = request.getDelayMs() != null ? request.getDelayMs() : 4000L;
            String url = insuranceUrl + "/api/v1/insurance/verify/" + request.getCardNumber() + "?delayMs=" + delayMs;
            log.info("Đang xác thực thẻ bảo hiểm {} (timeout hiện tại={}s, delayMs={})",
                    request.getCardNumber(), timeoutSeconds, delayMs);

            Map<?, ?> insuranceResp = restTemplate.getForObject(url, Map.class);
            double discountPercent = insuranceResp != null && insuranceResp.get("discountPercent") instanceof Number n
                    ? n.doubleValue()
                    : 0.0;

            double originalPrice = request.getMedicinePrice();
            double discountAmount = originalPrice * (discountPercent / 100.0);
            double finalPrice = originalPrice - discountAmount;

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("status", 200);
            result.put("cardNumber", request.getCardNumber());
            result.put("originalPrice", originalPrice);
            result.put("discountPercent", discountPercent);
            result.put("discountAmount", discountAmount);
            result.put("finalPrice", finalPrice);
            result.put("timeoutSeconds", timeoutSeconds);
            result.put("note", "Xác thực bảo hiểm thành công");
            return ResponseEntity.ok(result);
        });
    }

    public CompletableFuture<ResponseEntity<Map<String, Object>>> insuranceFallback(
            InsuranceVerifyRequest request, Throwable t) {
        log.warn("Fallback xác thực bảo hiểm cho thẻ {} (timeout={}s). Lý do: {}",
                request.getCardNumber(), timeoutSeconds, t.getMessage());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", 200);
        result.put("cardNumber", request.getCardNumber());
        result.put("originalPrice", request.getMedicinePrice());
        result.put("discountPercent", 0.0);
        result.put("discountAmount", 0.0);
        result.put("finalPrice", request.getMedicinePrice());
        result.put("timeoutSeconds", timeoutSeconds);
        result.put("note", "Xác thực bảo hiểm sau");
        return CompletableFuture.completedFuture(ResponseEntity.ok(result));
    }
}
