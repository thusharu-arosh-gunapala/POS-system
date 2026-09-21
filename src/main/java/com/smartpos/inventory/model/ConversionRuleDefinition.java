package com.smartpos.inventory.model;

import java.math.BigDecimal;

public record ConversionRuleDefinition(
        Long sourceProductId,
        Long targetProductId,
        BigDecimal ratioDecimal) {
}