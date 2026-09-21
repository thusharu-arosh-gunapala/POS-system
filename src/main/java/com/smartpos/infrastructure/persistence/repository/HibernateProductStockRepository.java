package com.smartpos.infrastructure.persistence.repository;

import com.smartpos.infrastructure.persistence.HibernateSessionContext;
import com.smartpos.infrastructure.persistence.entity.ProductEntity;
import com.smartpos.inventory.model.ProductStock;
import com.smartpos.inventory.model.ProductType;
import com.smartpos.inventory.repository.ProductStockRepository;
import org.hibernate.LockMode;
import org.hibernate.Session;

import java.util.Optional;

public class HibernateProductStockRepository implements ProductStockRepository {
    @Override
    public Optional<ProductStock> findByIdForUpdate(Long productId) {
        Session session = HibernateSessionContext.currentSession();
        ProductEntity entity = session.get(ProductEntity.class, productId, LockMode.PESSIMISTIC_WRITE);
        if (entity == null) {
            return Optional.empty();
        }

        ProductStock stock = new ProductStock(
                entity.getId(),
                entity.getName(),
                ProductType.valueOf(entity.getProductType()),
                entity.getCurrentStock()
        );

        return Optional.of(stock);
    }

    @Override
    public void save(ProductStock productStock) {
        Session session = HibernateSessionContext.currentSession();
        ProductEntity entity = session.get(ProductEntity.class, productStock.productId(), LockMode.PESSIMISTIC_WRITE);
        if (entity == null) {
            throw new IllegalStateException("Product not found for save: " + productStock.productId());
        }
        entity.setCurrentStock(productStock.currentStock());
        session.merge(entity);
    }
}
