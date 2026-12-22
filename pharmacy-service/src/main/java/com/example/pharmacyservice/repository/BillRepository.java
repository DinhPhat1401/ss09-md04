package com.example.pharmacyservice.repository;

import com.example.pharmacyservice.entity.Bill;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillRepository extends JpaRepository<Bill, Long> {
}
