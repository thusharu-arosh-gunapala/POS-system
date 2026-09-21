package com.smartpos.inventory.repository;

import com.smartpos.inventory.model.ConversionRecord;
import com.smartpos.inventory.model.ConversionRuleDefinition;

import java.util.Optional;

public interface StockConversionRepository {
    ConversionRecord save(ConversionRecord record);

    Optional<ConversionRecord> findByIdForUpdate(Long id);

    void update(ConversionRecord record);

    Optional<ConversionRuleDefinition> findActiveRuleByTargetProductId(Long targetProductId);
}
