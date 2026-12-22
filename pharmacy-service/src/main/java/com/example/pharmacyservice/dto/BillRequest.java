package com.example.pharmacyservice.dto;

public class BillRequest {
    private String customerName;
    private double medicineTotal;

    public BillRequest() {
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
}
