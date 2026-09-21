package com.smartpos.presentation.modules;

public record CustomerLookupResult(
        Long customerId,
        String customerCode,
        String customerName,
        String phone) {
}
