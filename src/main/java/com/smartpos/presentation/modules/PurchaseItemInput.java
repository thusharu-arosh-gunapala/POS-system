package com.smartpos.presentation.modules;

import java.math.BigDecimal;

public record PurchaseItemInput(String productCode, BigDecimal quantity, BigDecimal unitCost) {
}
