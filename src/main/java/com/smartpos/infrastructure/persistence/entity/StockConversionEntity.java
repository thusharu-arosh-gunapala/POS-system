package com.smartpos.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_conversions")
public class StockConversionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversion_no", nullable = false)
    private String conversionNo;

    @Column(name = "conversion_date", nullable = false)
    private LocalDateTime conversionDate;

    @Column(name = "rule_id", nullable = false)
    private Long ruleId;

    @Column(name = "source_product_id", nullable = false)
    private Long sourceProductId;

    @Column(name = "target_product_id", nullable = false)
    private Long targetProductId;

    @Column(name = "source_qty_deducted", nullable = false)
    private BigDecimal sourceQtyDeducted;

    @Column(name = "target_qty_added", nullable = false)
    private BigDecimal targetQtyAdded;

    @Column(name = "ratio_used", nullable = false)
    private BigDecimal ratioUsed;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "is_voided", nullable = false)
    private boolean voided;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public Long getSourceProductId() {
        return sourceProductId;
    }

    public Long getTargetProductId() {
        return targetProductId;
    }

    public BigDecimal getSourceQtyDeducted() {
        return sourceQtyDeducted;
    }

    public BigDecimal getTargetQtyAdded() {
        return targetQtyAdded;
    }

    public BigDecimal getRatioUsed() {
        return ratioUsed;
    }

    public boolean isVoided() {
        return voided;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setConversionNo(String conversionNo) {
        this.conversionNo = conversionNo;
    }

    public void setConversionDate(LocalDateTime conversionDate) {
        this.conversionDate = conversionDate;
    }

    public void setRuleId(Long ruleId) {
        this.ruleId = ruleId;
    }

    public void setSourceProductId(Long sourceProductId) {
        this.sourceProductId = sourceProductId;
    }

    public void setTargetProductId(Long targetProductId) {
        this.targetProductId = targetProductId;
    }

    public void setSourceQtyDeducted(BigDecimal sourceQtyDeducted) {
        this.sourceQtyDeducted = sourceQtyDeducted;
    }

    public void setTargetQtyAdded(BigDecimal targetQtyAdded) {
        this.targetQtyAdded = targetQtyAdded;
    }

    public void setRatioUsed(BigDecimal ratioUsed) {
        this.ratioUsed = ratioUsed;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public void setVoided(boolean voided) {
        this.voided = voided;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
