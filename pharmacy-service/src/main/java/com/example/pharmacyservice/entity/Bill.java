package com.example.pharmacyservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "bills")
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerName;
    private double medicineTotal;
    private double vatRate;
    private double vatAmount;
    private double finalTotal;
    private String eInvoiceCode;
    private String status;
    private LocalDateTime createdAt;

    public Bill() {
    }

    public Bill(String customerName, double medicineTotal, double vatRate, double vatAmount,
                double finalTotal, String eInvoiceCode, String status) {
        this.customerName = customerName;
        this.medicineTotal = medicineTotal;
        this.vatRate = vatRate;
        this.vatAmount = vatAmount;
        this.finalTotal = finalTotal;
        this.eInvoiceCode = eInvoiceCode;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public double getMedicineTotal() {
        return medicineTotal;
    }

    public void setMedicineTotal(double medicineTotal) {
        this.medicineTotal = medicineTotal;
    }

    public double getVatRate() {
        return vatRate;
    }

    public void setVatRate(double vatRate) {
        this.vatRate = vatRate;
    }

    public double getVatAmount() {
        return vatAmount;
    }

    public void setVatAmount(double vatAmount) {
        this.vatAmount = vatAmount;
    }

    public double getFinalTotal() {
        return finalTotal;
    }

    public void setFinalTotal(double finalTotal) {
        this.finalTotal = finalTotal;
    }

    public String geteInvoiceCode() {
        return eInvoiceCode;
    }

    public void seteInvoiceCode(String eInvoiceCode) {
        this.eInvoiceCode = eInvoiceCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
