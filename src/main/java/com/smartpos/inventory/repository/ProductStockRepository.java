package com.smartpos.inventory.repository;

import com.smartpos.inventory.model.ProductStock;

import java.util.Optional;

public interface ProductStockRepository {
    Optional<ProductStock> findByIdForUpdate(Long productId);

    void save(ProductStock productStock);
}
