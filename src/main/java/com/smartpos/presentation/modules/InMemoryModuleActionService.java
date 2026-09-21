package com.smartpos.presentation.modules;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.List;
import java.util.Map;

public class InMemoryModuleActionService implements ModuleActionService {
    private final InMemoryModuleStore store;

    public InMemoryModuleActionService(InMemoryModuleStore store) {
        this.store = store;
    }

    @Override
    public void addRecord(ModuleId moduleId, List<String> values, Long userId) {
        if (moduleId == ModuleId.CONVERSION_RULES) {
            store.upsert(moduleId, "", values);
            return;
        }
        if (moduleId == ModuleId.USERS) {
            store.upsert(moduleId, "", values);
            return;
        }
        if ((moduleId == ModuleId.PRODUCTS || moduleId == ModuleId.SUPPLIERS || moduleId == ModuleId.CUSTOMERS)
                && !values.isEmpty() && values.get(0).isBlank()) {
            if (moduleId == ModuleId.PRODUCTS) {
                values.set(0, store.claimNextProductCode());
            } else {
                String prefix = moduleId == ModuleId.SUPPLIERS ? "SUP" : "CUS";
                values.set(0, autoCode(prefix));
            }
        }
        store.upsert(moduleId == ModuleId.STOCK ? ModuleId.PRODUCTS : moduleId, values.get(0), values);
    }

    private String autoCode(String prefix) {
        if ("PRD".equals(prefix)) {
            return store.claimNextProductCode();
        }
        return prefix + "-" + String.format(Locale.ROOT, "%05d", (long) (Math.random() * 100000L));
    }

    @Override
    public void updateRecord(ModuleId moduleId, String key, List<String> values, Long userId) {
        store.upsert(moduleId == ModuleId.STOCK ? ModuleId.PRODUCTS : moduleId, key, values);
    }

    @Override
    public void deleteRecord(ModuleId moduleId, String key, Long userId) {
        store.delete(moduleId == ModuleId.STOCK ? ModuleId.PRODUCTS : moduleId, key);
    }

    @Override
    public void recordPurchase(String supplierCode, String productCode, BigDecimal quantity, BigDecimal unitCost,
            Long userId) {
        store.addPurchase(supplierCode, productCode, quantity, unitCost);
    }

    @Override
    public void recordSale(String productCode, BigDecimal quantity, Long userId) {
        store.addSale(productCode, quantity);
    }

    @Override
    public void createConversion(String targetProductCode, BigDecimal targetQuantity, Long userId) {
        store.addConversion(targetProductCode, targetQuantity);
    }

    @Override
    public void reverseConversion(String conversionNo, String reason, Long userId) {
        throw new UnsupportedOperationException("Conversion reverse is not supported in in-memory mode.");
    }

    @Override
    public void adjustStock(String productCode, BigDecimal quantity, boolean increase, String reason, Long userId) {
        store.adjustStock(productCode, quantity, increase, reason);
    }

    @Override
    public void refundSale(String invoiceNo, Long userId) {
        throw new UnsupportedOperationException("Refund is not supported in in-memory mode.");
    }

    @Override
    public CheckoutResult checkout(BillingCart cart, String paymentMethod, Long customerId, Long userId,
            BigDecimal discountTotal) {
        return store.checkout(cart, paymentMethod, customerId, userId, discountTotal);
    }

    @Override
    public void createPurchase(String supplierCode, List<PurchaseItemInput> items, String paymentMethod,
            BigDecimal paidAmount, LocalDateTime purchaseDate, Long userId) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("At least one purchase item is required.");
        }
        PurchaseItemInput first = items.get(0);
        store.addPurchase(supplierCode, first.productCode(), first.quantity(), first.unitCost());
    }

    @Override
    public void updatePurchase(String purchaseNo, String supplierCode, List<PurchaseItemInput> items,
            String paymentMethod, BigDecimal paidAmount, LocalDateTime purchaseDate, Long userId) {
        throw new UnsupportedOperationException("Purchase edit is not supported in in-memory mode.");
    }

    @Override
    public void cancelPurchase(String purchaseNo, Long userId) {
        throw new UnsupportedOperationException("Purchase cancel is not supported in in-memory mode.");
    }

    @Override
    public void saveSettings(Map<String, String> settings, Long userId) {
        store.saveSettings(settings);
    }

    @Override
    public Long submitPettyCash(Long userId, BigDecimal openingAmount, String notes) {
        return 0L;
    }

    @Override
    public Long createCashierShift(Long cashierUserId, BigDecimal openingAmount, String notes, Long requestedBy) {
        throw new IllegalStateException(
                "Only cashier users can submit petty cash opening. Use cashier account to start shift.");
    }

    @Override
    public void approvePettyCash(Long pettyCashId, Long approvedBy) {
    }

    @Override
    public void rejectPettyCash(Long pettyCashId) {
    }

    @Override
    public void closePettyCash(Long pettyCashId, BigDecimal closingAmount) {
    }

    @Override
    public Long requestCloseRegister(Long userId, BigDecimal closingAmount, String notes) {
        return 0L;
    }

    @Override
    public void approveCloseRegister(Long registerId, Long approvedBy) {
    }

    @Override
    public void rejectCloseRegister(Long registerId, Long approvedBy) {
    }

    @Override
    public Long createSalesReturn(String invoiceNo, String reasonCode, String reasonDetails, String resolution,
            BigDecimal requestedAmount, Long userId) {
        throw new UnsupportedOperationException("Returns are not supported in in-memory mode.");
    }

    @Override
    public Long createPurchaseReturn(String purchaseNo, String reasonCode, String reasonDetails,
            BigDecimal requestedAmount,
            Long userId) {
        throw new UnsupportedOperationException("Returns are not supported in in-memory mode.");
    }

    @Override
    public void approveSalesReturn(String returnNumber, Long userId) {
        throw new UnsupportedOperationException("Returns are not supported in in-memory mode.");
    }

    @Override
    public void rejectSalesReturn(String returnNumber, String rejectionReason, Long userId) {
        throw new UnsupportedOperationException("Returns are not supported in in-memory mode.");
    }

    @Override
    public void approvePurchaseReturn(String returnNumber, Long userId) {
        throw new UnsupportedOperationException("Returns are not supported in in-memory mode.");
    }

    @Override
    public void rejectPurchaseReturn(String returnNumber, String rejectionReason, Long userId) {
        throw new UnsupportedOperationException("Returns are not supported in in-memory mode.");
    }
}
