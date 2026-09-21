package com.smartpos.inventory.repository;

import com.smartpos.inventory.model.StockMovement;

public interface StockMovementRepository {
    void save(StockMovement movement);
}
