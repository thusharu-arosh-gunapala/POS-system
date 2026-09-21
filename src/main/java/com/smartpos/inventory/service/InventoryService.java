package com.smartpos.inventory.service;

import com.smartpos.inventory.model.ConversionRecord;
import com.smartpos.inventory.model.ConversionRuleDefinition;
import com.smartpos.inventory.model.ProductStock;
import com.smartpos.inventory.model.ProductType;
import com.smartpos.inventory.model.StockMovement;
import com.smartpos.inventory.model.StockMovementType;
import com.smartpos.inventory.repository.ProductStockRepository;
import com.smartpos.inventory.repository.StockConversionRepository;
import com.smartpos.inventory.repository.StockMovementRepository;
import com.smartpos.inventory.repository.TransactionManager;
import com.smartpos.inventory.service.command.CreateConversionCommand;
import com.smartpos.inventory.service.command.AdjustmentStockCommand;
import com.smartpos.inventory.service.command.PurchaseStockCommand;
import com.smartpos.inventory.service.command.SaleStockCommand;
import com.smartpos.inventory.service.command.UpdateConversionCommand;
import com.smartpos.inventory.service.command.VoidConversionCommand;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class InventoryService {
    private final ProductStockRepository productStockRepository;
    private final StockMovementRepository stockMovementRepository;
    private final StockConversionRepository stockConversionRepository;
    private final TransactionManager transactionManager;

    public InventoryService(
            ProductStockRepository productStockRepository,
            StockMovementRepository stockMovementRepository,
            StockConversionRepository stockConversionRepository,
            TransactionManager transactionManager) {
        this.productStockRepository = productStockRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.stockConversionRepository = stockConversionRepository;
        this.transactionManager = transactionManager;
    }

    public void recordPurchase(PurchaseStockCommand command) {
        validatePositive(command.quantity(), "Purchase quantity must be greater than zero");

        transactionManager.inTransaction(() -> {
            recordPurchaseWithinTransaction(command);
        });
    }

    public void recordSale(SaleStockCommand command) {
        validatePositive(command.quantity(), "Sale quantity must be greater than zero");

        transactionManager.inTransaction(() -> {
            recordSaleWithinTransaction(command);
        });
    }

    public void adjustStock(AdjustmentStockCommand command) {
        validatePositive(command.quantity(), "Adjustment quantity must be greater than zero");
        if (command.reason() == null || command.reason().isBlank()) {
            throw new InventoryException("Adjustment reason is required");
        }

        transactionManager.inTransaction(() -> {
            adjustStockWithinTransaction(command);
        });
    }

    public void adjustStockWithinTransaction(AdjustmentStockCommand command) {
        validatePositive(command.quantity(), "Adjustment quantity must be greater than zero");
        if (command.reason() == null || command.reason().isBlank()) {
            throw new InventoryException("Adjustment reason is required");
        }

        ProductStock product = mustGetProduct(command.productId());
        if (command.increase()) {
            product.add(command.quantity());
        } else {
            ensureSufficientStock(product, command.quantity());
            product.deduct(command.quantity());
        }
        productStockRepository.save(product);

        stockMovementRepository.save(new StockMovement(
                product.productId(),
                command.increase() ? StockMovementType.ADJUSTMENT_IN : StockMovementType.ADJUSTMENT_OUT,
                command.increase() ? command.quantity() : BigDecimal.ZERO,
                command.increase() ? BigDecimal.ZERO : command.quantity(),
                product.currentStock(),
                "ADJUSTMENT",
            product.productId(),
                command.reason(),
                command.userId(),
                LocalDateTime.now()));
    }

    public void recordPurchaseWithinTransaction(PurchaseStockCommand command) {
        validatePositive(command.quantity(), "Purchase quantity must be greater than zero");

        ProductStock product = mustGetProduct(command.productId());
        product.add(command.quantity());
        productStockRepository.save(product);

        stockMovementRepository.save(new StockMovement(
                product.productId(),
                StockMovementType.PURCHASE_IN,
                command.quantity(),
                BigDecimal.ZERO,
                product.currentStock(),
                "PURCHASE",
                command.purchaseId(),
                command.reason(),
                command.userId(),
                LocalDateTime.now()));
    }

    public void recordSaleWithinTransaction(SaleStockCommand command) {
        validatePositive(command.quantity(), "Sale quantity must be greater than zero");

        ProductStock product = mustGetProduct(command.productId());
        ensureSufficientStock(product, command.quantity());
        product.deduct(command.quantity());
        productStockRepository.save(product);

        stockMovementRepository.save(new StockMovement(
                product.productId(),
                StockMovementType.SALE_OUT,
                BigDecimal.ZERO,
                command.quantity(),
                product.currentStock(),
                "SALE",
                command.saleId(),
                command.reason(),
                command.userId(),
                LocalDateTime.now()));
    }

    public ConversionRecord createConversion(CreateConversionCommand command) {
        validatePositive(command.sourceQtyDeducted(), "Source quantity must be greater than zero");
        validatePositive(command.targetQtyAdded(), "Target quantity must be greater than zero");

        final ConversionRecord[] result = new ConversionRecord[1];

        transactionManager.inTransaction(() -> {
            ProductStock source = mustGetProduct(command.sourceProductId());
            ProductStock target = mustGetProduct(command.targetProductId());

            validateBulkToPacked(source, target);

            ensureSufficientStock(source, command.sourceQtyDeducted());

            source.deduct(command.sourceQtyDeducted());
            target.add(command.targetQtyAdded());

            productStockRepository.save(source);
            productStockRepository.save(target);

            ConversionRecord saved = stockConversionRepository.save(new ConversionRecord(
                    null,
                    source.productId(),
                    target.productId(),
                    command.sourceQtyDeducted(),
                    command.targetQtyAdded(),
                    command.ratioUsed(),
                    false,
                    LocalDateTime.now(),
                    command.userId()));

            logMovement(source, StockMovementType.CONVERSION_OUT, BigDecimal.ZERO, command.sourceQtyDeducted(),
                    "CONVERSION", saved.id(), command.notes(), command.userId());

            logMovement(target, StockMovementType.CONVERSION_IN, command.targetQtyAdded(), BigDecimal.ZERO,
                    "CONVERSION", saved.id(), command.notes(), command.userId());

            result[0] = saved;
        });

        return result[0];
    }

    public ConversionRecord createPackingConversion(Long targetProductId, BigDecimal packetQuantity, Long userId,
            String notes) {
        validatePositive(packetQuantity, "Packet quantity must be greater than zero");

        final ConversionRecord[] result = new ConversionRecord[1];

        transactionManager.inTransaction(() -> {
            ProductStock target = mustGetProduct(targetProductId);
            if (target.productType() != ProductType.PACKED) {
                throw new InventoryException("Target product must be PACKED for stock conversion");
            }

            ConversionRuleDefinition rule = stockConversionRepository.findActiveRuleByTargetProductId(targetProductId)
                    .orElseThrow(() -> new InventoryException(
                            "No active conversion rule found for target product: " + target.productName()));

            ProductStock source = mustGetProduct(rule.sourceProductId());
            validateBulkToPacked(source, target);

            BigDecimal sourceQtyRequired = packetQuantity
                    .multiply(rule.ratioDecimal())
                    .setScale(3, RoundingMode.HALF_UP);
            validatePositive(sourceQtyRequired, "Calculated source quantity must be greater than zero");

            ensureSufficientStock(source, sourceQtyRequired);

            source.deduct(sourceQtyRequired);
            target.add(packetQuantity);

            productStockRepository.save(source);
            productStockRepository.save(target);

            ConversionRecord saved = stockConversionRepository.save(new ConversionRecord(
                    null,
                    source.productId(),
                    target.productId(),
                    sourceQtyRequired,
                    packetQuantity,
                    rule.ratioDecimal(),
                    false,
                    LocalDateTime.now(),
                    userId));

            logMovement(source, StockMovementType.CONVERSION_OUT, BigDecimal.ZERO, sourceQtyRequired,
                    "CONVERSION", saved.id(), notes, userId);

            logMovement(target, StockMovementType.CONVERSION_IN, packetQuantity, BigDecimal.ZERO,
                    "CONVERSION", saved.id(), notes, userId);

            result[0] = saved;
        });

        return result[0];
    }

    public void updateConversion(UpdateConversionCommand command) {
        validatePositive(command.newSourceQtyDeducted(), "Source quantity must be greater than zero");
        validatePositive(command.newTargetQtyAdded(), "Target quantity must be greater than zero");

        transactionManager.inTransaction(() -> {
            ConversionRecord oldRecord = stockConversionRepository.findByIdForUpdate(command.conversionId())
                    .orElseThrow(() -> new InventoryException("Conversion record not found"));

            if (oldRecord.voided()) {
                throw new InventoryException("Cannot edit a voided conversion record");
            }

            ProductStock source = mustGetProduct(oldRecord.sourceProductId());
            ProductStock target = mustGetProduct(oldRecord.targetProductId());

            source.add(oldRecord.sourceQtyDeducted());
            ensureSufficientStock(target, oldRecord.targetQtyAdded());
            target.deduct(oldRecord.targetQtyAdded());

            ensureSufficientStock(source, command.newSourceQtyDeducted());
            source.deduct(command.newSourceQtyDeducted());
            target.add(command.newTargetQtyAdded());

            productStockRepository.save(source);
            productStockRepository.save(target);

            ConversionRecord updatedRecord = new ConversionRecord(
                    oldRecord.id(),
                    oldRecord.sourceProductId(),
                    oldRecord.targetProductId(),
                    command.newSourceQtyDeducted(),
                    command.newTargetQtyAdded(),
                    command.newRatioUsed(),
                    false,
                    oldRecord.createdAt(),
                    oldRecord.createdBy());
            stockConversionRepository.update(updatedRecord);

            logMovement(source, StockMovementType.CONVERSION_EDIT_REVERSE, oldRecord.sourceQtyDeducted(),
                    BigDecimal.ZERO,
                    "CONVERSION_EDIT", oldRecord.id(), "Reverse old source deduction", command.userId());
            logMovement(target, StockMovementType.CONVERSION_EDIT_REVERSE, BigDecimal.ZERO, oldRecord.targetQtyAdded(),
                    "CONVERSION_EDIT", oldRecord.id(), "Reverse old target increment", command.userId());

            logMovement(source, StockMovementType.CONVERSION_EDIT_APPLY, BigDecimal.ZERO,
                    command.newSourceQtyDeducted(),
                    "CONVERSION_EDIT", oldRecord.id(), command.notes(), command.userId());
            logMovement(target, StockMovementType.CONVERSION_EDIT_APPLY, command.newTargetQtyAdded(), BigDecimal.ZERO,
                    "CONVERSION_EDIT", oldRecord.id(), command.notes(), command.userId());
        });
    }

    public void voidConversion(VoidConversionCommand command) {
        transactionManager.inTransaction(() -> {
            ConversionRecord record = stockConversionRepository.findByIdForUpdate(command.conversionId())
                    .orElseThrow(() -> new InventoryException("Conversion record not found"));

            if (record.voided()) {
                throw new InventoryException("Conversion record already voided");
            }

            ProductStock source = mustGetProduct(record.sourceProductId());
            ProductStock target = mustGetProduct(record.targetProductId());

            ensureSufficientStock(target, record.targetQtyAdded());

            source.add(record.sourceQtyDeducted());
            target.deduct(record.targetQtyAdded());

            productStockRepository.save(source);
            productStockRepository.save(target);

            ConversionRecord voided = new ConversionRecord(
                    record.id(),
                    record.sourceProductId(),
                    record.targetProductId(),
                    record.sourceQtyDeducted(),
                    record.targetQtyAdded(),
                    record.ratioUsed(),
                    true,
                    record.createdAt(),
                    record.createdBy());
            stockConversionRepository.update(voided);

            logMovement(source, StockMovementType.CONVERSION_VOID_REVERSE, record.sourceQtyDeducted(), BigDecimal.ZERO,
                    "CONVERSION_VOID", record.id(), command.reason(), command.userId());
            logMovement(target, StockMovementType.CONVERSION_VOID_REVERSE, BigDecimal.ZERO, record.targetQtyAdded(),
                    "CONVERSION_VOID", record.id(), command.reason(), command.userId());
        });
    }

    private ProductStock mustGetProduct(Long productId) {
        return productStockRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new InventoryException("Product not found: " + productId));
    }

    private void ensureSufficientStock(ProductStock product, BigDecimal required) {
        if (product.currentStock().compareTo(required) < 0) {
            throw new InventoryException("Insufficient stock for product: " + product.productName());
        }
    }

    private void validatePositive(BigDecimal value, String message) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InventoryException(message);
        }
    }

    private void validateBulkToPacked(ProductStock source, ProductStock target) {
        if (source.productType() != ProductType.BULK) {
            throw new InventoryException("Source product must be BULK for stock conversion");
        }
        if (target.productType() != ProductType.PACKED) {
            throw new InventoryException("Target product must be PACKED for stock conversion");
        }
    }

    private void logMovement(
            ProductStock product,
            StockMovementType type,
            BigDecimal qtyIn,
            BigDecimal qtyOut,
            String refType,
            Long refId,
            String reason,
            Long userId) {
        stockMovementRepository.save(new StockMovement(
                product.productId(),
                type,
                qtyIn,
                qtyOut,
                product.currentStock(),
                refType,
                refId,
                reason,
                userId,
                LocalDateTime.now()));
    }
}
