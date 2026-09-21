package com.smartpos.infrastructure.persistence.repository;

import com.smartpos.infrastructure.persistence.HibernateSessionContext;
import com.smartpos.infrastructure.persistence.entity.StockMovementEntity;
import com.smartpos.inventory.model.StockMovement;
import com.smartpos.inventory.repository.StockMovementRepository;
import org.hibernate.Session;

public class HibernateStockMovementRepository implements StockMovementRepository {
    @Override
    public void save(StockMovement movement) {
        Session session = HibernateSessionContext.currentSession();
        StockMovementEntity entity = new StockMovementEntity();
        entity.setProductId(movement.productId());
        entity.setMovementType(movement.movementType().name());
        entity.setQtyIn(movement.qtyIn());
        entity.setQtyOut(movement.qtyOut());
        entity.setBalanceAfter(movement.balanceAfter());
        entity.setRefType(movement.refType());
        entity.setRefId(movement.refId());
        entity.setReason(movement.reason());
        entity.setCreatedBy(movement.createdBy());
        entity.setCreatedAt(movement.createdAt());

        session.persist(entity);
    }
}
