package com.smartpos.infrastructure;

import com.smartpos.infrastructure.persistence.repository.HibernateProductStockRepository;
import com.smartpos.infrastructure.persistence.repository.HibernateStockConversionRepository;
import com.smartpos.infrastructure.persistence.repository.HibernateStockMovementRepository;
import com.smartpos.infrastructure.persistence.repository.HibernateTransactionManager;
import com.smartpos.inventory.service.InventoryService;
import com.smartpos.presentation.modules.HibernateModuleDataService;
import com.smartpos.presentation.modules.HibernateModuleActionService;
import com.smartpos.presentation.modules.ModuleActionService;
import com.smartpos.presentation.modules.ModuleDataService;

public final class Bootstrap {
    private Bootstrap() {
    }

    public static InventoryService inventoryService() {
        return new InventoryService(
                new HibernateProductStockRepository(),
                new HibernateStockMovementRepository(),
                new HibernateStockConversionRepository(),
                new HibernateTransactionManager()
        );
    }

    public static ModuleDataService moduleDataService() {
        return new HibernateModuleDataService();
    }

    public static ModuleActionService moduleActionService(InventoryService inventoryService) {
        return new HibernateModuleActionService(inventoryService);
    }
}
