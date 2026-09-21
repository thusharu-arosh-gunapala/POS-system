package com.smartpos.presentation.modules;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;

public interface ModuleActionService {
        void addRecord(ModuleId moduleId, List<String> values, Long userId);

        void updateRecord(ModuleId moduleId, String key, List<String> values, Long userId);

        void deleteRecord(ModuleId moduleId, String key, Long userId);

        void recordPurchase(String supplierCode, String productCode, BigDecimal quantity, BigDecimal unitCost,
                        Long userId);

        void recordSale(String productCode, BigDecimal quantity, Long userId);

        void createConversion(String targetProductCode, BigDecimal targetQuantity, Long userId);

        void reverseConversion(String conversionNo, String reason, Long userId);

        void adjustStock(String productCode, BigDecimal quantity, boolean increase, String reason, Long userId);

        void refundSale(String invoiceNo, Long userId);

        CheckoutResult checkout(BillingCart cart, String paymentMethod, Long customerId, Long userId,
                        BigDecimal discountTotal);

        void createPurchase(String supplierCode, List<PurchaseItemInput> items, String paymentMethod,
                        BigDecimal paidAmount,
                        LocalDateTime purchaseDate, Long userId);

        void updatePurchase(String purchaseNo, String supplierCode, List<PurchaseItemInput> items, String paymentMethod,
                        BigDecimal paidAmount, LocalDateTime purchaseDate, Long userId);

        void cancelPurchase(String purchaseNo, Long userId);

        void saveSettings(Map<String, String> settings, Long userId);

        Long submitPettyCash(Long userId, BigDecimal openingAmount, String notes);

        Long createCashierShift(Long cashierUserId, BigDecimal openingAmount, String notes, Long requestedBy);

        void approvePettyCash(Long pettyCashId, Long approvedBy);

        void rejectPettyCash(Long pettyCashId);

        void closePettyCash(Long pettyCashId, BigDecimal closingAmount);

        Long requestCloseRegister(Long userId, BigDecimal closingAmount, String notes);

        void approveCloseRegister(Long registerId, Long approvedBy);

        void rejectCloseRegister(Long registerId, Long approvedBy);

        Long createSalesReturn(String invoiceNo, String reasonCode, String reasonDetails, String resolution,
                        BigDecimal requestedAmount, Long userId);

        Long createPurchaseReturn(String purchaseNo, String reasonCode, String reasonDetails,
                        BigDecimal requestedAmount,
                        Long userId);

        void approveSalesReturn(String returnNumber, Long userId);

        void rejectSalesReturn(String returnNumber, String rejectionReason, Long userId);

        void approvePurchaseReturn(String returnNumber, Long userId);

        void rejectPurchaseReturn(String returnNumber, String rejectionReason, Long userId);
}
