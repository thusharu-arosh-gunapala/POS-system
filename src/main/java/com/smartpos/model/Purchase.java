package com.smartpos.model;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.math.BigDecimal;

/**
 * Purchase Model Class
 * Represents a purchase order
 */
public class Purchase {
    private int purchaseId;
    private int supplierId;
    private String invoiceNumber;
    private LocalDate purchaseDate;
    private BigDecimal grandTotal;
    private BigDecimal discount;
    private BigDecimal paidAmount;
    private BigDecimal balanceAmount;
    private String paymentMethod; // Cash, Card, Bank Transfer, Credit
    private String purchaseStatus; // Completed, Pending, Cancelled
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Additional fields for display
    private String supplierName;

    // Constructors
    public Purchase() {
    }

    public Purchase(int supplierId, String invoiceNumber, LocalDate purchaseDate,
            BigDecimal grandTotal, BigDecimal discount, BigDecimal paidAmount,
            BigDecimal balanceAmount, String paymentMethod, String purchaseStatus) {
        this.supplierId = supplierId;
        this.invoiceNumber = invoiceNumber;
        this.purchaseDate = purchaseDate;
        this.grandTotal = grandTotal;
        this.discount = discount;
        this.paidAmount = paidAmount;
        this.balanceAmount = balanceAmount;
        this.paymentMethod = paymentMethod;
        this.purchaseStatus = purchaseStatus;
    }

    public Purchase(int purchaseId, int supplierId, String invoiceNumber, LocalDate purchaseDate,
            BigDecimal grandTotal, BigDecimal discount, BigDecimal paidAmount,
            BigDecimal balanceAmount, String paymentMethod, String purchaseStatus) {
        this.purchaseId = purchaseId;
        this.supplierId = supplierId;
        this.invoiceNumber = invoiceNumber;
        this.purchaseDate = purchaseDate;
        this.grandTotal = grandTotal;
        this.discount = discount;
        this.paidAmount = paidAmount;
        this.balanceAmount = balanceAmount;
        this.paymentMethod = paymentMethod;
        this.purchaseStatus = purchaseStatus;
    }

    // Getters and Setters
    public int getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(int purchaseId) {
        this.purchaseId = purchaseId;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public void setGrandTotal(BigDecimal grandTotal) {
        this.grandTotal = grandTotal;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public void setDiscount(BigDecimal discount) {
        this.discount = discount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public BigDecimal getBalanceAmount() {
        return balanceAmount;
    }

    public void setBalanceAmount(BigDecimal balanceAmount) {
        this.balanceAmount = balanceAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPurchaseStatus() {
        return purchaseStatus;
    }

    public void setPurchaseStatus(String purchaseStatus) {
        this.purchaseStatus = purchaseStatus;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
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

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    @Override
    public String toString() {
        return "Purchase{" +
                "purchaseId=" + purchaseId +
                ", invoiceNumber='" + invoiceNumber + '\'' +
                ", purchaseDate=" + purchaseDate +
                ", grandTotal=" + grandTotal +
                '}';
    }
}
