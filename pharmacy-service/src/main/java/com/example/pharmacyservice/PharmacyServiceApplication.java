package com.example.pharmacyservice;

import com.example.pharmacyservice.entity.Medicine;
import com.example.pharmacyservice.repository.MedicineRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class PharmacyServiceApplication {

    private static final Logger log = LoggerFactory.getLogger(PharmacyServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(PharmacyServiceApplication.class, args);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    /**
     * Bài 1: Hiển thị tên chi nhánh & hotline lấy từ Config Server khi khởi động
     * và khởi tạo dữ liệu thuốc cục bộ trong PostgreSQL.
     */
    @Bean
    CommandLineRunner initPharmacy(
            MedicineRepository medicineRepository,
            @Value("${app.branch-name:Unknown Branch}") String branchName,
            @Value("${app.hotline:N/A}") String hotline) {
        return args -> {
            log.info("==========================================================");
            log.info("PHARMACY SERVICE STARTED SUCCESSFULLY");
            log.info("Chi nhanh (app.branch-name): {}", branchName);
            log.info("Hotline   (app.hotline)    : {}", hotline);
            log.info("==========================================================");

            if (medicineRepository.count() == 0) {
                medicineRepository.save(new Medicine("PARA500", "Paracetamol 500mg", 150, 25000.0));
                medicineRepository.save(new Medicine("AMOX500", "Amoxicillin 500mg", 80, 45000.0));
                medicineRepository.save(new Medicine("VITC1000", "Vitamin C 1000mg", 200, 35000.0));
            }
        };
    }
}
