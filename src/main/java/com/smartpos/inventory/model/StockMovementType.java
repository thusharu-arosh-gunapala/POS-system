package com.smartpos.inventory.model;

public enum StockMovementType {
    PURCHASE_IN,
    SALE_OUT,
    CONVERSION_OUT,
    CONVERSION_IN,
    CONVERSION_EDIT_REVERSE,
    CONVERSION_EDIT_APPLY,
    CONVERSION_VOID_REVERSE,
    ADJUSTMENT_IN,
    ADJUSTMENT_OUT
}
