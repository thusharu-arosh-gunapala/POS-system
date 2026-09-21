package com.smartpos.inventory.service.command;

public record VoidConversionCommand(
        Long conversionId,
        Long userId,
        String reason
) {
}
