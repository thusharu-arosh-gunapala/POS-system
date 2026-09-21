package com.smartpos.infrastructure.persistence.repository;

import com.smartpos.infrastructure.persistence.HibernateSessionContext;
import com.smartpos.infrastructure.persistence.entity.StockConversionEntity;
import com.smartpos.inventory.model.ConversionRecord;
import com.smartpos.inventory.model.ConversionRuleDefinition;
import com.smartpos.inventory.repository.StockConversionRepository;
import org.hibernate.LockMode;
import org.hibernate.Session;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public class HibernateStockConversionRepository implements StockConversionRepository {
    @Override
    public ConversionRecord save(ConversionRecord record) {
        Session session = HibernateSessionContext.currentSession();
        Long ruleId = resolveRuleId(session, record.sourceProductId(), record.targetProductId());

        StockConversionEntity entity = new StockConversionEntity();
        entity.setConversionNo("CNV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        entity.setConversionDate(LocalDateTime.now());
        entity.setRuleId(ruleId);
        entity.setSourceProductId(record.sourceProductId());
        entity.setTargetProductId(record.targetProductId());
        entity.setSourceQtyDeducted(record.sourceQtyDeducted());
        entity.setTargetQtyAdded(record.targetQtyAdded());
        entity.setRatioUsed(record.ratioUsed());
        entity.setNotes(null);
        entity.setCreatedBy(record.createdBy());
        entity.setVoided(record.voided());
        entity.setCreatedAt(record.createdAt());
        session.persist(entity);

        return new ConversionRecord(
                entity.getId(),
                entity.getSourceProductId(),
                entity.getTargetProductId(),
                entity.getSourceQtyDeducted(),
                entity.getTargetQtyAdded(),
                entity.getRatioUsed(),
                entity.isVoided(),
                entity.getCreatedAt(),
                entity.getCreatedBy());
    }

    @Override
    public Optional<ConversionRecord> findByIdForUpdate(Long id) {
        Session session = HibernateSessionContext.currentSession();
        StockConversionEntity entity = session.get(StockConversionEntity.class, id, LockMode.PESSIMISTIC_WRITE);
        if (entity == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(entity));
    }

    @Override
    public void update(ConversionRecord record) {
        Session session = HibernateSessionContext.currentSession();
        StockConversionEntity entity = session.get(StockConversionEntity.class, record.id(),
                LockMode.PESSIMISTIC_WRITE);
        if (entity == null) {
            throw new IllegalStateException("Conversion not found: " + record.id());
        }

        Long ruleId = resolveRuleId(session, record.sourceProductId(), record.targetProductId());

        entity.setRuleId(ruleId);
        entity.setSourceQtyDeducted(record.sourceQtyDeducted());
        entity.setTargetQtyAdded(record.targetQtyAdded());
        entity.setRatioUsed(record.ratioUsed());
        entity.setVoided(record.voided());
        session.merge(entity);
    }

    @Override
    public Optional<ConversionRuleDefinition> findActiveRuleByTargetProductId(Long targetProductId) {
        Session session = HibernateSessionContext.currentSession();
        Object row = session.createNativeQuery("""
                SELECT source_product_id, target_product_id, ratio_decimal
                FROM conversion_rules
                WHERE target_product_id = :targetProductId
                  AND is_active = 1
                LIMIT 1
                """)
                .setParameter("targetProductId", targetProductId)
                .uniqueResult();

        if (row == null) {
            return Optional.empty();
        }

        Object[] cols = (Object[]) row;
        return Optional.of(new ConversionRuleDefinition(
                ((Number) cols[0]).longValue(),
                ((Number) cols[1]).longValue(),
                new java.math.BigDecimal(cols[2].toString())));
    }

    private ConversionRecord toDomain(StockConversionEntity entity) {
        return new ConversionRecord(
                entity.getId(),
                entity.getSourceProductId(),
                entity.getTargetProductId(),
                entity.getSourceQtyDeducted(),
                entity.getTargetQtyAdded(),
                entity.getRatioUsed(),
                entity.isVoided(),
                entity.getCreatedAt(),
                entity.getCreatedBy());
    }

    private Long resolveRuleId(Session session, Long sourceProductId, Long targetProductId) {
        Object id = session.createNativeQuery("""
                SELECT id
                FROM conversion_rules
                WHERE source_product_id = :source
                  AND target_product_id = :target
                  AND is_active = 1
                LIMIT 1
                """)
                .setParameter("source", sourceProductId)
                .setParameter("target", targetProductId)
                .uniqueResult();

        if (id == null) {
            throw new IllegalStateException("No active conversion rule found for source "
                    + sourceProductId + " and target " + targetProductId);
        }

        return ((Number) id).longValue();
    }
}
