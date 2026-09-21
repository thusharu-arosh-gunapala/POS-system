# SmartPOS System Module Blueprint

Updated: 2026-04-23

## 1. Purpose

This blueprint explains what happens in each module of the current SmartPOS implementation:

- How users enter the module
- What data is read
- What actions can write/update data
- Which modules are fully transactional and which are currently scaffolded

This is based on the current JavaFX + Hibernate code in this repository.

## 2. End-to-End Runtime Flow

1. App startup
- Runs Flyway migrations.
- Builds real services using Hibernate repositories.
- If DB startup fails, falls back to in-memory demo mode.

2. Login
- User authenticates via AuthService.
- Session is started for authenticated user.

3. Main shell
- Sidebar/menu modules are filtered by permission.
- Landing page is decided by role and settings.
- Cashier access is gated by petty cash/open register status.

4. Module page rendering
- ModulePageFactory maps ModuleId to concrete page builder.
- Most modules call ModuleDataService for read and ModuleActionService for writes.
- Every non-dashboard/non-reports page gets a Module Reports popup launcher.

## 3. Authorization Model In Practice

- Role-based and permission-code based access is enforced in UI navigation.
- Action-level permission checks are enforced again in HibernateModuleActionService (server-side style protection).
- Cashier gate:
  - Without approved opening cash, cashier is restricted to Petty Cash.
  - If close is pending, cashier can be redirected to Sales for close workflow handling.

## 4. Module Status Legend

- Fully wired: reads and writes backed by DB logic.
- Partially wired: key functions work, some actions are placeholder dialogs.
- Scaffolded: UI shell exists, DB/business logic still minimal or simulated.

## 5. Module-by-Module Blueprint

### 5.1 Dashboard (Fully wired)

Entry:
- Default for admin/manager (if permitted).

Reads:
- KPI metrics
- Daily sales trend
- Monthly income vs expense trend
- Top products
- Sales by category
- Purchases by supplier

Writes:
- None directly.

Purpose:
- Executive summary and quick operational visibility.

### 5.2 POS Billing (Fully wired)

Entry:
- POS module in sidebar.

Reads:
- Product search for scan/search workflow.
- Settings affecting POS behavior.

Writes:
- Checkout transaction:
  - Inserts sales header
  - Inserts sale items
  - Inserts sale payment
  - Updates stock through InventoryService transactional stock deduction

Controls:
- Cashier cannot checkout until opening cash is approved.

Purpose:
- Fast billing with stock-safe transactional posting.

### 5.3 Sales History (Fully wired)

Reads:
- Paginated sales history
- Sales detail by invoice
- Sales summary

Writes:
- Refund sale action (where enabled by flow and status)
- Export/report preview actions

Purpose:
- Investigate invoices, monitor cashier activity, support return/refund operations.

### 5.4 Products (Fully wired)

Reads:
- Product master rows with category, price, stock, status.

Writes:
- Add product
- Update product
- Delete product (soft/hard behavior depends on SQL path)

Special behavior:
- Auto product code generation when blank.
- Barcode uniqueness checks.
- Packed product flow can auto-link conversion rules.

Purpose:
- Master catalog and stock-bearing item governance.

### 5.5 Categories (Fully wired)

Reads:
- Category rows with product count and status.

Writes:
- Add/update/delete category.

Purpose:
- Product taxonomy and grouping.

### 5.6 Suppliers (Fully wired)

Reads:
- Supplier list with aggregate purchase totals.

Writes:
- Add/update/delete supplier.

Purpose:
- Procurement partner management.

### 5.7 Customers (Fully wired)

Reads:
- Customer list and commercial history fields.

Writes:
- Add/update/delete customer.

Purpose:
- Customer profile and sales relationship tracking.

### 5.8 Purchases (Fully wired)

Reads:
- Purchase list by filters
- Purchase detail by purchase number

Writes:
- Create purchase
- Update purchase
- Cancel purchase

Transactional behavior:
- Purchase item inserts are coupled with InventoryService stock-in commands.

Purpose:
- GRN-like stock intake and supplier payable lifecycle.

### 5.9 Stock (Fully wired)

Reads:
- Stock overview rows
- Stock movement history rows

Writes:
- Stock adjustment
- Conversion creation shortcuts

Purpose:
- Operational stock control and traceability.

### 5.10 Production (Partially wired)

Reads:
- Production records and production item rollups.

Writes:
- Create/update/delete production records via module service.

Purpose:
- Production batch lifecycle and yield/cost context.

Notes:
- Core CRUD is present; depth of production accounting depends on downstream integrations.

### 5.11 Conversion Rules (Fully wired)

Reads:
- Rules list and candidate products.

Writes:
- Add/update/delete conversion rules.

Purpose:
- Define source-to-target ratio logic for repacking/conversion.

### 5.12 Conversions / Stock Conversion (Fully wired)

Reads:
- Conversion history
- Product and rule context

Writes:
- Create conversion
- Reverse conversion

Transactional behavior:
- Conversion updates stock movement atomically through inventory transaction boundaries.

Purpose:
- Repacking and transformation with audit-safe stock integrity.

### 5.13 Users (Fully wired)

Reads:
- User list with permission metadata.
- Permission code catalog from DB.

Writes:
- Add/update/delete user
- Role/permission adjustments (as exposed by UI paths)

Purpose:
- Access lifecycle and security administration.

### 5.14 Reports (Partially wired)

Current design:
- Dedicated Reports page exists.
- Module Reports popup is attached to most module pages.

Reads:
- Pulls report preview data from module service methods (sales, stock, purchases, returns, etc.).

Writes:
- Export/print style actions in UI.

Purpose:
- Distributed reporting entry model (reports are launched in context of each module).

### 5.15 Petty Cash (Fully wired for approval workflow)

Reads:
- Today petty cash status
- Pending open requests
- Pending close requests
- Petty cash history

Writes:
- Submit opening cash
- Approve/reject opening
- Request close register
- Approve/reject close register

Purpose:
- Cash drawer control and cashier compliance gate.

### 5.16 Settings (Fully wired)

Reads:
- Runtime settings map

Writes:
- Save setting updates through module action service

Operational impact:
- Affects POS behavior, UI behavior, hardware profile flags, tax/receipt/system toggles.

### 5.17 Financial (Partially wired)

Reads:
- Petty cash/day-state data for dashboard cards and approval tables

Writes:
- Opening/closing cash workflow actions are wired
- Expense/voucher operations are currently UI-driven placeholders for deeper posting integration

Purpose:
- Finance operations hub combining cash controls, expenses, vouchers, and reconciliation entry points.

### 5.18 Returns (Fully wired for returns lifecycle)

Reads:
- Sales return list
- Purchase return list
- Return analytics

Writes:
- Create sales return
- Create purchase return
- Approve/reject sales return
- Approve/reject purchase return

Transactional behavior:
- Approval updates status and stock effects (sales return approval adds stock back through inventory service).

Purpose:
- Controlled return handling with approval and ledger consistency.

### 5.19 Multi Branch (Scaffolded)

Reads:
- Currently static/sample table rows.

Writes:
- None yet.

Purpose:
- UI scaffold for future branch registry and inter-branch transfer orchestration.

### 5.20 Hardware (Partially wired / simulated integration)

Reads:
- Loads hardware profile values from settings.

Writes:
- No direct device-driver writes; current actions run simulated tests/popups.

Purpose:
- Operator-facing hardware profile validation screen.

### 5.21 Activity Logs (Scaffolded UI)

Reads:
- UI tabs and table structures are present.

Writes:
- No direct module write actions.

Important note:
- Backend action logging exists in HibernateModuleActionService (user_activity_logs inserts), but this page is not yet fully bound to those data sources.

### 5.22 Backup & Restore (Scaffolded)

Reads:
- Static/sample backup job and history tables.

Writes:
- None yet.

Purpose:
- Placeholder for future backup scheduling and restore orchestration.

## 6. Cross-Module Data Flow Summary

1. Product/Supplier/Category/Customer masters feed POS, Purchases, Stock, Reports.
2. Purchases increase stock and update supplier-linked financial exposure.
3. POS checkout decreases stock, creates sales ledger rows, and payment records.
4. Returns can reverse financial/stock effects depending on approval outcome.
5. Conversions and production alter stock composition while preserving movement auditability.
6. Petty cash and cash register approvals gate cashier operational access.
7. Settings and permissions influence visibility and behavior of all modules.

## 7. Current Gaps To Reach Full Enterprise Blueprint

Priority 1:
- Bind Activity Logs page to real audit tables.
- Replace static Multi Branch and Backup/Restore data with persistence-backed services.

Priority 2:
- Complete financial expense/voucher posting into ledger tables and report outputs.
- Add real hardware driver adapters (printer/scanner/scale/customer display).

Priority 3:
- Expand report catalog into centralized saved presets/export automation.

## 8. Primary Source Files For This Blueprint

- src/main/java/com/smartpos/App.java
- src/main/java/com/smartpos/infrastructure/Bootstrap.java
- src/main/java/com/smartpos/presentation/MainShellView.java
- src/main/java/com/smartpos/presentation/modules/ModuleId.java
- src/main/java/com/smartpos/presentation/modules/ModulePageFactory.java
- src/main/java/com/smartpos/presentation/modules/ModuleDataService.java
- src/main/java/com/smartpos/presentation/modules/ModuleActionService.java
- src/main/java/com/smartpos/presentation/modules/HibernateModuleDataService.java
- src/main/java/com/smartpos/presentation/modules/HibernateModuleActionService.java
- src/main/java/com/smartpos/financial/FinancialDashboard.java
- src/main/java/com/smartpos/financial/ReturnsManagementModule.java
- src/main/java/com/smartpos/financial/ActivityLoggingModule.java

## 9. File-Level Flow (Module Files In Your Screenshot)

This section explains the exact responsibilities of the files in the modules folder you highlighted.

### 9.1 Shared Contracts and DTOs

- BillingCart.java
  - In-memory cart model used by POS page before checkout.
  - Handles add/update/remove items, discount application, tax and grand total calculation.
  - Checkout services consume this object as input.

- CheckoutResult.java
  - Immutable result returned by checkout.
  - Carries invoice and amount breakdown values for UI confirmation and print flow.

- DashboardMetrics.java
  - Lightweight DTO for dashboard KPI cards.

- ModuleId.java
  - Canonical list of module identifiers.
  - Used by navigation, page factory routing, and generic CRUD routing.

- ModuleDataService.java
  - Read-side contract used by all module pages.
  - Implemented by HibernateModuleDataService (real DB) and InMemoryModuleDataService (fallback/demo).

- ModuleActionService.java
  - Write-side contract used by all module pages.
  - Implemented by HibernateModuleActionService (real DB/transactions) and InMemoryModuleActionService (fallback/demo).

### 9.2 Main UI Router

- ModulePageFactory.java
  - Builds JavaFX page nodes for each ModuleId.
  - Uses ModuleDataService for reading and ModuleActionService for writes.
  - Adds module report launcher popups to most module pages.
  - This is the central place where module screens are composed and wired.

### 9.3 Real Persistence Implementations

- HibernateModuleDataService.java
  - Real SQL read queries for dashboard, listing grids, history pages, analytics, and settings.
  - rowsFor(moduleId) acts as generic source for many CRUD tables.
  - Provides advanced reads such as sales history, purchase rows, stock overview, returns analytics.

- HibernateModuleActionService.java
  - Real transactional write logic with validation + permission checks.
  - Handles generic add/update/delete by ModuleId.
  - Handles business-critical flows:
    - POS checkout (sales, sale_items, sale_payments, stock deduction)
    - Purchase create/update/cancel with stock-in integration
    - Conversion and reversal support
    - Returns create/approve/reject with stock and status effects
    - Settings and cash/register workflows

### 9.4 Demo/Fallback Implementations

- InMemoryModuleStore.java
  - In-memory data store and counters used when DB is unavailable.
  - Keeps products/customers/suppliers/purchases/sales/rules lists.
  - Applies stock mutations for sales, purchases, conversions, and checkout.

- InMemoryModuleDataService.java
  - Read-side adapter over InMemoryModuleStore.
  - Supports basic list/search/settings/stock overview behavior.
  - Many advanced analytics/history endpoints return empty/default values.

- InMemoryModuleActionService.java
  - Write-side adapter over InMemoryModuleStore.
  - Supports basic CRUD, checkout, purchase, stock adjust, conversion create.
  - Several advanced operations intentionally throw UnsupportedOperationException in demo mode.

### 9.5 How These Files Work Together

1. ModulePageFactory page handlers call ModuleDataService and ModuleActionService interfaces.
2. At app bootstrap, Hibernate implementations are selected when DB is healthy.
3. If startup DB initialization fails, app switches to in-memory implementations.
4. BillingCart is assembled in POS UI and passed to checkout.
5. Checkout returns CheckoutResult to UI for confirmation/receipt paths.
6. Dashboard cards consume DashboardMetrics from the active data service.