# SmartPOS System File Blueprint

Updated: 2026-04-23

## 1. What This Blueprint Covers

This document explains what happens across the source files in this system:

- Startup and wiring flow
- Which files define contracts vs implementations
- Which files run real DB logic vs in-memory fallback logic
- How data moves from UI pages to service layer to persistence

## 2. Runtime Execution Flow (High Level)

1. Entry point starts the JavaFX app.
2. App runs Flyway DB migrations.
3. App builds Hibernate-backed services.
4. If DB fails, app falls back to in-memory services.
5. User logs in through auth service.
6. Main shell renders permission-filtered sidebar.
7. Module pages call:
   - read methods from ModuleDataService
   - write methods from ModuleActionService
8. Inventory-critical writes go through InventoryService with transaction boundaries.

## 3. Core Startup Files

- src/main/java/com/smartpos/Launcher.java
  - Minimal launcher that delegates to App.main.

- src/main/java/com/smartpos/App.java
  - Main JavaFX application lifecycle.
  - Runs migrations, builds services, handles fallback mode, and switches scenes between login and shell.

- src/main/java/com/smartpos/infrastructure/Bootstrap.java
  - Central factory for real implementations:
    - InventoryService
    - HibernateModuleDataService
    - HibernateModuleActionService

## 4. Config and DB Initialization

- src/main/java/com/smartpos/config/AppProperties.java
  - Loads application.properties and exposes key lookup.

- src/main/java/com/smartpos/infrastructure/db/DatabaseInitializer.java
  - Configures and runs Flyway migrations at startup.

- src/main/java/com/smartpos/infrastructure/persistence/HibernateUtil.java
  - Builds global Hibernate SessionFactory.

- src/main/java/com/smartpos/infrastructure/persistence/HibernateSessionContext.java
  - Thread-local style current-session holder used by repositories/services.

## 5. Security Layer Files

- src/main/java/com/smartpos/security/AuthService.java
  - Auth contract.

- src/main/java/com/smartpos/security/HibernateAuthService.java
  - Real DB login, bcrypt password verification, permission loading, admin hash self-heal logic.

- src/main/java/com/smartpos/security/InMemoryAuthService.java
  - Demo login users when DB is unavailable.

- src/main/java/com/smartpos/security/AccessControlService.java
  - Permission check policy for module visibility.

- src/main/java/com/smartpos/security/Permission.java
  - Permission code enum used across module visibility and action authorization.

- src/main/java/com/smartpos/security/RoleName.java
  - Role enum.

- src/main/java/com/smartpos/security/UserPrincipal.java
  - Logged-in identity + role + allowed/denied permission sets.

- src/main/java/com/smartpos/security/SessionManager.java
  - In-memory runtime session holder for current user and start time.

## 6. Inventory Domain and Transaction Core

### 6.1 Domain Models

- src/main/java/com/smartpos/inventory/model/ProductStock.java
- src/main/java/com/smartpos/inventory/model/ProductType.java
- src/main/java/com/smartpos/inventory/model/StockMovement.java
- src/main/java/com/smartpos/inventory/model/StockMovementType.java
- src/main/java/com/smartpos/inventory/model/ConversionRecord.java
- src/main/java/com/smartpos/inventory/model/ConversionRuleDefinition.java

Purpose:
- Core stock and conversion domain entities used by service logic.

### 6.2 Repository Contracts

- src/main/java/com/smartpos/inventory/repository/ProductStockRepository.java
- src/main/java/com/smartpos/inventory/repository/StockMovementRepository.java
- src/main/java/com/smartpos/inventory/repository/StockConversionRepository.java
- src/main/java/com/smartpos/inventory/repository/TransactionManager.java

Purpose:
- Abstractions that decouple business logic from persistence details.

### 6.3 Service + Commands

- src/main/java/com/smartpos/inventory/service/InventoryService.java
  - Critical business engine for stock-safe operations:
    - purchase in
    - sale out
    - stock adjustment
    - conversion create/edit/void
  - Enforces validation + stock sufficiency + movement logging.

- src/main/java/com/smartpos/inventory/service/InventoryException.java
  - Domain-specific runtime exception.

- src/main/java/com/smartpos/inventory/service/command/AdjustmentStockCommand.java
- src/main/java/com/smartpos/inventory/service/command/PurchaseStockCommand.java
- src/main/java/com/smartpos/inventory/service/command/SaleStockCommand.java
- src/main/java/com/smartpos/inventory/service/command/CreateConversionCommand.java
- src/main/java/com/smartpos/inventory/service/command/UpdateConversionCommand.java
- src/main/java/com/smartpos/inventory/service/command/VoidConversionCommand.java

Purpose:
- Input DTOs for explicit, validated inventory operations.

## 7. Hibernate Persistence Implementations

### 7.1 Entity Mapping Files

- src/main/java/com/smartpos/infrastructure/persistence/entity/ProductEntity.java
- src/main/java/com/smartpos/infrastructure/persistence/entity/StockMovementEntity.java
- src/main/java/com/smartpos/infrastructure/persistence/entity/StockConversionEntity.java

Purpose:
- ORM mappings used by repository implementations.

### 7.2 Repository Implementations

- src/main/java/com/smartpos/infrastructure/persistence/repository/HibernateProductStockRepository.java
  - Product stock locking/load/save for inventory operations.

- src/main/java/com/smartpos/infrastructure/persistence/repository/HibernateStockMovementRepository.java
  - Persists movement ledger rows.

- src/main/java/com/smartpos/infrastructure/persistence/repository/HibernateStockConversionRepository.java
  - Persists conversion records and resolves active conversion rules.

- src/main/java/com/smartpos/infrastructure/persistence/repository/HibernateTransactionManager.java
  - Transaction wrapper used by InventoryService.

## 8. Presentation Shell Files

- src/main/java/com/smartpos/presentation/LoginView.java
  - Login screen UI and submit handler callback.

- src/main/java/com/smartpos/presentation/MainShellView.java
  - Main app shell:
    - sidebar/menu
    - top bar
    - module navigation
    - role/permission guarded access

- src/main/java/com/smartpos/presentation/ThemeManager.java
  - Theme toggling and stylesheet handling.

## 9. Module Contracts and Shared DTO Files

- src/main/java/com/smartpos/presentation/modules/ModuleId.java
  - Enum of all modules.

- src/main/java/com/smartpos/presentation/modules/ModuleDataService.java
  - Read-side contract used by module pages.

- src/main/java/com/smartpos/presentation/modules/ModuleActionService.java
  - Write-side contract used by module pages.

- src/main/java/com/smartpos/presentation/modules/BillingCart.java
  - POS cart model and amount calculation helper.

- src/main/java/com/smartpos/presentation/modules/CheckoutResult.java
  - Checkout result payload.

- src/main/java/com/smartpos/presentation/modules/DashboardMetrics.java
  - Dashboard KPI payload.

- src/main/java/com/smartpos/presentation/modules/ProductLookup.java
- src/main/java/com/smartpos/presentation/modules/PurchaseFilter.java
- src/main/java/com/smartpos/presentation/modules/PurchaseItemInput.java
- src/main/java/com/smartpos/presentation/modules/PurchaseItemDetail.java
- src/main/java/com/smartpos/presentation/modules/PurchaseRecordDetail.java
- src/main/java/com/smartpos/presentation/modules/SalesHistoryFilter.java
- src/main/java/com/smartpos/presentation/modules/SalesHistoryRow.java
- src/main/java/com/smartpos/presentation/modules/SalesHistoryItem.java
- src/main/java/com/smartpos/presentation/modules/SalesHistoryDetail.java
- src/main/java/com/smartpos/presentation/modules/SalesDailySummary.java

Purpose:
- Typed read/write DTOs used by module views and services.

## 10. Module UI Composition File

- src/main/java/com/smartpos/presentation/modules/ModulePageFactory.java
  - The central module page builder.
  - Maps ModuleId to each concrete page (POS, Sales, Products, Purchases, Stock, Returns, etc.).
  - Wires UI events to ModuleDataService and ModuleActionService.
  - Includes module report popup integration.

## 11. Real Module Service Implementations

- src/main/java/com/smartpos/presentation/modules/HibernateModuleDataService.java
  - Real SQL-backed reads for dashboards, table listings, filters, history, settings, and analytics.

- src/main/java/com/smartpos/presentation/modules/HibernateModuleActionService.java
  - Real transactional writes with permission checks:
    - generic add/update/delete by module
    - POS checkout
    - purchase lifecycle
    - stock/conversion actions
    - settings save
    - petty cash/open-close approval actions
    - sales/purchase return create and approval actions

## 12. In-Memory Fallback Module Implementations

- src/main/java/com/smartpos/presentation/modules/InMemoryModuleStore.java
  - In-memory lists + counters + stock mutation helpers.

- src/main/java/com/smartpos/presentation/modules/InMemoryModuleDataService.java
  - Demo read implementation with limited analytics.

- src/main/java/com/smartpos/presentation/modules/InMemoryModuleActionService.java
  - Demo write implementation for basic CRUD/checkout/stock actions.
  - Some enterprise actions intentionally unsupported in fallback mode.

## 13. Specialized Financial Module Files

- src/main/java/com/smartpos/financial/FinancialDashboard.java
  - Financial management page UI (cash registry, approvals, KPI cards).

- src/main/java/com/smartpos/financial/ReturnsManagementModule.java
  - Sales returns + purchase returns + analytics UI, with create/approve/reject flows.

- src/main/java/com/smartpos/financial/ActivityLoggingModule.java
  - Audit/logging UI scaffold and tabs.

- src/main/java/com/smartpos/cashier/model/PettyCash.java
  - Cashier petty cash model object.

## 14. Resource Files Blueprint

- src/main/resources/application.properties
  - DB and runtime configuration keys loaded by AppProperties.

- src/main/resources/styles/app.css
- src/main/resources/styles/theme-light.css
- src/main/resources/styles/theme-dark.css
  - UI styling and theme definitions.

- src/main/resources/db/migration/V1__schema.sql through V25__returns_approval_metadata.sql
  - Flyway migration chain for schema, seed data, settings, petty cash, production, financial, returns,
    activity logs, multi-branch, hardware, backup/reporting infrastructure, and enterprise permissions.

## 15. How To Read The Codebase Fast

If you want to understand behavior quickly, read in this order:

1. src/main/java/com/smartpos/App.java
2. src/main/java/com/smartpos/presentation/MainShellView.java
3. src/main/java/com/smartpos/presentation/modules/ModulePageFactory.java
4. src/main/java/com/smartpos/presentation/modules/ModuleDataService.java
5. src/main/java/com/smartpos/presentation/modules/ModuleActionService.java
6. src/main/java/com/smartpos/presentation/modules/HibernateModuleDataService.java
7. src/main/java/com/smartpos/presentation/modules/HibernateModuleActionService.java
8. src/main/java/com/smartpos/inventory/service/InventoryService.java
9. src/main/java/com/smartpos/security/HibernateAuthService.java
10. src/main/resources/db/migration/V1__schema.sql

This sequence shows UI entry, routing, service contracts, real implementations, core stock engine,
security, and DB design in minimal passes.