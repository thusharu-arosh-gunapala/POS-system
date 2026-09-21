package com.smartpos.model;

import java.time.LocalDateTime;
import java.math.BigDecimal;

/**
 * Customer Model Class
 * Represents a customer in the POS system
 */
public class Customer {
    private int customerId;
    private String customerName;
    private String phone;
    private String email;
    private String address;
    private String customerType; // Retail, Wholesale, Shop Customer
    private BigDecimal creditLimit;
    private BigDecimal outstandingBalance;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Constructors
    public Customer() {
    }

    public Customer(String customerName, String phone, String email, String address,
            String customerType, BigDecimal creditLimit, BigDecimal outstandingBalance, String status) {
        this.customerName = customerName;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.customerType = customerType;
        this.creditLimit = creditLimit;
        this.outstandingBalance = outstandingBalance;
        this.status = status;
    }

    public Customer(int customerId, String customerName, String phone, String email,
            String address, String customerType, BigDecimal creditLimit,
            BigDecimal outstandingBalance, String status) {
        this.customerId = customerId;
        this.customerName = customerName;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.customerType = customerType;
        this.creditLimit = creditLimit;
        this.outstandingBalance = outstandingBalance;
        this.status = status;
    }

    // Getters and Setters
    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCustomerType() {
        return customerType;
    }

    public void setCustomerType(String customerType) {
        this.customerType = customerType;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }

    public BigDecimal getOutstandingBalance() {
        return outstandingBalance;
    }

    public void setOutstandingBalance(BigDecimal outstandingBalance) {
        this.outstandingBalance = outstandingBalance;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "Customer{" +
                "customerId=" + customerId +
                ", customerName='" + customerName + '\'' +
                ", phone='" + phone + '\'' +
                ", email='" + email + '\'' +
                ", outstandingBalance=" + outstandingBalance +
                '}';
    }
}
