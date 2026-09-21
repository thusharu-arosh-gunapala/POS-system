package com.smartpos.presentation.modules;

import java.math.BigDecimal;

public record PurchaseItemDetail(String productCode, String productName, BigDecimal quantity, BigDecimal unitCost,
        BigDecimal subtotal) {
}
