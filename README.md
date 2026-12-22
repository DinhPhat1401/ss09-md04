# ss09-md04

Hệ thống Microservices **Quản trị chuỗi hiệu thuốc (Pharmacy)** cho **Session 09 (Bài 1 → Bài 6)** sử dụng **Spring Cloud Config Server + Git + Actuator `@RefreshScope` + Resilience4j**.

## 1. Kiến trúc các Service & Cổng (Ports)

| Module | Port | Database | Vai trò |
|---|---|---|---|
| `config-server` | `8888` | Git (`pharmacy-config-repo`) | Quản trị cấu hình tập trung đọc từ GitHub repo `ss09-md04` |
| `pharmacy-service` | `8081` | PostgreSQL `pharmacy_db` | Dịch vụ hiệu thuốc chính (**Bài 1, 2, 3, 4, 5, 6**) |
| `warehouse-service` | `8082` | - | Kho tổng kiểm tra hàng tồn (**Bài 3 & 4**) |
| `einvoice-service` | `8083` | - | Dịch vụ xuất hóa đơn điện tử (**Bài 5**) |
| `insurance-service` | `8084` | - | Dịch vụ xác thực thẻ bảo hiểm phản hồi chậm (**Bài 6**) |

## 2. Khởi chạy hệ thống

1. Đảm bảo PostgreSQL (`localhost:5432`, user `postgres`, password `123456`) có database `pharmacy_db`.
2. Khởi chạy `config-server` trước, sau đó chạy các service còn lại:

```powershell
.\gradlew.bat :config-server:bootRun
.\gradlew.bat :warehouse-service:bootRun
.\gradlew.bat :einvoice-service:bootRun
.\gradlew.bat :insurance-service:bootRun
.\gradlew.bat :pharmacy-service:bootRun
```

## 3. Hướng dẫn kiểm thử lần lượt Bài 1 → Bài 6

### Bài 1: Cấu hình tập trung với Config Server & Git
- File cấu hình trên Git: `pharmacy-config-repo/pharmacy-service.properties` (chứa `spring.datasource.url`, `app.branch-name=Nha Thuoc So 1`, `app.hotline=1900xxxx`).
- Khi khởi động `pharmacy-service`, console sẽ tự in tên chi nhánh & hotline lấy từ Git.
- Kiểm tra qua API: `GET http://localhost:8081/api/v1/pharmacy/info`

### Bài 2: Cập nhật nóng VAT với `@RefreshScope` & `/actuator/refresh`
- Gọi tính tiền hóa đơn:
  - `POST http://localhost:8081/api/v1/bill`
  - Body:
    ```json
    {
      "customerName": "Nguyễn Văn A",
      "medicineTotal": 100000
    }
    ```
- Sửa `pharmacy.vat-rate=10` trong `pharmacy-config-repo/pharmacy-service.properties` trên Git (commit & push), sau đó gọi:
  - `POST http://localhost:8081/actuator/refresh`
- Gọi lại `POST http://localhost:8081/api/v1/bill` -> thuế VAT mới (`10%`) được áp dụng ngay lập tức mà không cần tắt Server.

### Bài 3 & Bài 4: Circuit Breaker (`warehouseCB`) + Fallback tồn kho cục bộ
- Tắt `warehouse-service` (`8082`), gọi 5 lần:
  - `GET http://localhost:8081/api/v1/pharmacy/warehouse/stock/PARA500`
- **Kết quả**:
  - Sau 5 lần lỗi (`failure-rate-threshold=50`, `wait-duration-in-open-state=20s`), mạch `warehouseCB` chuyển sang `OPEN` và fail-fast.
  - Hàm `checkWarehouseFallback` trả về HTTP `200` kèm thông báo `"Không thể kết nối kho tổng. Hệ thống sẽ sử dụng dữ liệu tồn kho cục bộ để tiếp tục giao dịch"` và tồn kho cục bộ từ `pharmacy_db`.

### Bài 5: Xuất hóa đơn điện tử với Retry + Rate Limiter + Fallback
- Tất cả cấu hình (`invoiceRetry`, `invoiceRateLimit`) lấy từ `config-server`.
- **Test Retry**: Tắt `einvoice-service` (`8083`) và gọi `POST http://localhost:8081/api/v1/bill` -> tự thử lại 3 lần cách nhau 2 giây -> nếu vẫn lỗi thì gọi fallback lưu hóa đơn ở trạng thái `PENDING_EINVOICE`.
- **Test Rate Limiter**: Gọi `POST http://localhost:8081/api/v1/bill` 6 lần liên tục trong 10 giây -> lần thứ 6 trả về HTTP `429 Too Many Requests`.

### Bài 6: Xác thực thẻ bảo hiểm (TimeLimiter động + Retry + CircuitBreaker 60% + Fallback)
- Gọi:
  - `POST http://localhost:8081/api/v1/pharmacy/insurance/verify`
  - Body:
    ```json
    {
      "cardNumber": "DN4010012345678",
      "medicinePrice": 500000,
      "delayMs": 4000
    }
    ```
- **Kết quả**:
  - Do `delayMs=4000` > `3s` timeout, `TimeLimiter` tự ngắt và gọi Fallback trả về `finalPrice = 500000` (giá chưa chiết khấu) kèm `"note": "Xác thực bảo hiểm sau"`.
  - Nếu tỷ lệ lỗi/timeout > `60%` (`insuranceVerifyCB`), mạch tự ngắt hoàn toàn.
  - **Đổi Timeout động từ xa (3s -> 1s)**: Sửa `pharmacy.insurance.timeout-seconds=1` trên Git -> gọi `POST http://localhost:8081/actuator/refresh` -> gửi lại request với `delayMs: 2000` sẽ bị ngắt ngay sau `1s` mà không cần restart!
