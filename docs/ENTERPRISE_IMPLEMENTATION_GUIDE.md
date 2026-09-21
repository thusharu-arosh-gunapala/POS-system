# SmartPOS Enterprise Implementation Guide (Sri Lanka)

Version: 1.0  
Date: 2026-04-20  
Platform: Java Desktop (JavaFX)

## 1. Scope and Product Direction

This guide defines a complete, scalable desktop POS architecture for:
- Grocery shops
- Supermarkets
- Bakeries
- Production-based businesses (curd, yogurt, repacking, confectionery, ice cream, etc.)

Business readiness goals:
- Real counter performance for retail billing
- Reliable stock and financial integrity
- Multi-branch operation readiness
- Hardware support (scanner, thermal/dot-matrix, drawer, customer display, scale)
- Strong security and auditability
- Premium, luxury-style UI/UX for long daily operations

## 2. Recommended Technology Stack

Core:
- Java 21 LTS
- JavaFX 21
- Maven
- MySQL 8 / MariaDB 10.6+
- Flyway for migrations
- HikariCP for DB pooling
- SLF4J + Logback for logging
- BCrypt for password hashing

Data and reporting:
- Hibernate ORM (or mixed strategy: JDBC for billing critical path)
- JasperReports or OpenHTMLToPDF for printable reports
- Apache POI for Excel export
- OpenCSV for CSV export

Hardware and integration:
- ZXing (barcode generation)
- Java Print Service + ESC/POS wrapper
- jSerialComm for scale and display serial adapters
- Twilio/local SMS gateway adapter interface

Packaging:
- jpackage for Windows installers
- Optional updater component per branch

## 3. Architecture (Layered + Modular)

Package map:
- com.smartpos.bootstrap
- com.smartpos.config
- com.smartpos.presentation
- com.smartpos.application
- com.smartpos.domain
- com.smartpos.infrastructure
- com.smartpos.integration
- com.smartpos.security
- com.smartpos.reporting

Layer responsibilities:
- presentation: JavaFX views, controllers, form validation, table filtering, keyboard flow
- application: use cases, DTO mapping, transaction orchestration
- domain: entities, aggregates, business rules, policies
- infrastructure: repositories, SQL/Hibernate, backup, logging, settings
- integration: printer/scanner/drawer/display/scale/SMS/cloud sync adapters
- security: auth, RBAC, activity logs, permission checks

## 4. Full Module Breakdown and Core Classes

### 4.1 Authentication and User Management
Features:
- Secure login, forced password change option, change password
- Role-based access with module/action granularity
- User activity tracking
- Role set: Admin, Cashier, Manager, Stock Keeper, Accountant, Production Manager, Branch Manager

Core classes:
- security/AuthService
- security/SessionManager
- security/AccessControlService
- security/PermissionEvaluator
- security/UserPrincipal
- user/UserService
- user/RoleService
- user/PermissionService
- audit/UserActivityLogService

Pages/forms:
- LoginView
- ChangePasswordDialog
- UserManagementPage
- RolePermissionMatrixPage
- UserActivityPage

### 4.2 Dashboard
Features:
- Today sales, invoice count, low stock, pending credits, supplier dues
- Recent invoices, expense summary
- Quick action cards

Core classes:
- dashboard/DashboardService
- dashboard/DashboardMetrics
- dashboard/AlertFeedService

Pages/forms:
- DashboardPage
- QuickActionPanel
- AlertsSidebar

### 4.3 Product Management
Features:
- Product CRUD, images, SKU, barcode, buying/selling, opening stock
- Department/category assignment
- Batch/expiry and reorder levels
- Active/inactive status

Core classes:
- inventory/product/ProductService
- inventory/product/ProductRepository
- inventory/product/BarcodeService
- inventory/product/ProductImageService
- inventory/stock/ReorderPolicyService

Pages/forms:
- ProductListPage
- ProductFormDialog
- ProductBatchDialog
- BarcodeLabelPrintDialog

### 4.4 Category and Department
Features:
- Category CRUD
- Department CRUD
- Assignment and bulk updates

Core classes:
- inventory/catalog/CategoryService
- inventory/catalog/DepartmentService

Pages/forms:
- CategoryManagementPage
- DepartmentManagementPage

### 4.5 POS Billing
Features:
- Fast cart, barcode scan, search, qty updates, discounts
- Cash and credit invoicing
- Hold/resume bill
- Invoice auto numbering
- Reprint receipt
- Sinhala and English receipts
- Customer display and cash drawer trigger

Core classes:
- cashier/SaleService
- cashier/BillingCart
- cashier/CheckoutService
- cashier/InvoiceNumberService
- cashier/ReceiptPrintService
- cashier/HoldBillService

Pages/forms:
- BillingPage
- HeldBillsPage
- InvoiceSearchReprintPage
- PaymentDialog

### 4.6 Customer Management
Features:
- Customer CRUD, credit accounts, outstanding balances
- Loyalty points
- Payment receipt for credit collection
- SMS notifications with business name

Core classes:
- customer/CustomerService
- customer/CreditAccountService
- customer/LoyaltyService
- customer/CreditCollectionService
- integration/sms/SmsNotificationService

Pages/forms:
- CustomerListPage
- CustomerFormDialog
- CreditCollectionPage
- LoyaltyLedgerPage

### 4.7 Supplier Management
Features:
- Supplier CRUD
- Supplier balances and payment history
- Purchase history and opening balances

Core classes:
- supplier/SupplierService
- supplier/SupplierLedgerService
- supplier/SupplierPaymentService

Pages/forms:
- SupplierListPage
- SupplierFormDialog
- SupplierLedgerPage

### 4.8 Purchase Management
Features:
- Purchase records
- GRN posting and stock update
- Purchase returns
- Supplier payment records

Core classes:
- purchase/PurchaseService
- purchase/GrnService
- purchase/PurchaseReturnService

Pages/forms:
- PurchaseEntryPage
- GrnPage
- PurchaseReturnsPage

### 4.9 Inventory and Stock
Features:
- Stock in/out, adjustment, wastage, movement history
- Batch stock and expiry
- Low stock alerts
- Inter-branch transfers
- Transfer to production

Core classes:
- inventory/stock/StockService
- inventory/stock/StockMovementService
- inventory/stock/StockAdjustmentService
- inventory/stock/WastageService
- inventory/stock/StockTransferService

Pages/forms:
- StockOverviewPage
- StockAdjustmentPage
- WastagePage
- StockTransferPage

### 4.10 Production Management
Features:
- GIN for raw material issue
- GPN for finished goods receive
- Automatic raw material reduction and FG increase
- Batch handling, wastage, cost support

Core classes:
- production/ProductionBatchService
- production/GinService
- production/GpnService
- production/ProductionCostService

Pages/forms:
- ProductionBatchPage
- GinPage
- GpnPage
- ProductionHistoryPage

### 4.11 Returns Management
Features:
- Sales returns and purchase returns
- Return reasons
- Refund or credit-note handling
- Stock auto update and history

Core classes:
- financial/ReturnsManagementService
- cashier/SalesReturnService
- purchase/PurchaseReturnService
- financial/CreditNoteService

Pages/forms:
- SalesReturnsPage
- PurchaseReturnsPage
- ReturnHistoryPage

### 4.12 Financial Module
Features:
- Cash vouchers
- Expense categories and expense entries
- Day summary and cashier shift close
- Cash book and daily in/out
- Supplier payments and credit receipts

Core classes:
- financial/CashBookService
- financial/ExpenseService
- financial/VoucherService
- financial/DayCloseService
- financial/CashierShiftService

Pages/forms:
- FinancialDashboardPage
- CashBookPage
- ExpenseEntryPage
- VoucherPage
- ShiftClosePage

### 4.13 Reports Module (90-report catalog)
Features:
- Filtered reporting with saved presets
- PDF print, CSV/Excel export
- Branch-wise and period-wise analysis

Core classes:
- reporting/ReportCatalogService
- reporting/ReportRunner
- reporting/ReportExportService
- reporting/templates/*

Pages/forms:
- ReportsCatalogPage
- ReportFilterPanel
- ReportPreviewPage

### 4.14 Multi-branch / Cloud / VPN
Features:
- Branch master data
- Branch-wise stock and invoices
- Inter-branch transfer and approval
- Sync-ready architecture (local + central)

Core classes:
- branch/BranchService
- branch/BranchConfigService
- sync/BranchSyncService
- sync/ConflictResolutionService

Pages/forms:
- BranchManagementPage
- SyncStatusPage

### 4.15 Backup and Security
Features:
- Scheduled and manual backup
- Restore workflow with audit logs
- Error logging and secure secrets handling

Core classes:
- infrastructure/backup/BackupScheduler
- infrastructure/backup/BackupService
- infrastructure/backup/RestoreService
- infrastructure/logging/ErrorLogService

Pages/forms:
- BackupSettingsPage
- BackupHistoryPage
- RestorePage

### 4.16 Hardware Integration
Features:
- Barcode scanner support
- Thermal and dot-matrix printing
- Cash drawer pulse
- Customer display
- Wired scale profiles (including Avery Berkel FX-50)

Core classes:
- integration/scanner/ScannerInputAdapter
- integration/printer/PrinterService
- integration/printer/ThermalPrinterAdapter
- integration/printer/DotMatrixPrinterAdapter
- integration/drawer/CashDrawerService
- integration/display/CustomerDisplayService
- integration/scale/WeighingScaleService

Pages/forms:
- HardwareDiagnosticsPage
- PrinterSettingsPage
- ScaleSettingsPage

### 4.17 Settings
Features:
- Business profile, invoice settings
- Printer and language settings
- Backup and SMS settings
- Loyalty and branch settings

Core classes:
- settings/AppSettingsService
- settings/InvoiceSettingsService
- settings/PrinterSettingsService
- settings/LoyaltySettingsService

Pages/forms:
- SettingsHomePage
- BusinessSettingsPage
- InvoiceSettingsPage
- LanguageSettingsPage
- SmsSettingsPage

## 5. Database Design (Normalized)

All transactional tables include:
- branch_id
- created_by
- created_at
- updated_at
- version (optimistic lock where needed)

### 5.1 Security and master
- branches
- users
- roles
- permissions
- role_permissions
- user_roles
- user_permission_overrides
- activity_logs
- login_audit

### 5.2 Products and inventory
- departments
- categories
- units
- products
- product_images
- product_barcodes
- product_batches
- stock_balances
- stock_movements
- stock_adjustments
- stock_wastage
- stock_transfers
- stock_transfer_items
- reorder_rules

### 5.3 Sales and returns
- sales
- sale_items
- sale_payments
- held_sales
- sale_returns
- sale_return_items
- credit_notes
- invoice_sequences

### 5.4 Customer and loyalty
- customers
- customer_credit_accounts
- customer_credit_transactions
- customer_receipts
- loyalty_accounts
- loyalty_transactions

### 5.5 Supplier and purchase
- suppliers
- supplier_opening_balances
- purchases
- purchase_items
- grn_headers
- grn_items
- purchase_returns
- purchase_return_items
- supplier_payments
- supplier_ledgers

### 5.6 Production
- production_batches
- gin_headers
- gin_items
- gpn_headers
- gpn_items
- production_wastage
- production_cost_lines

### 5.7 Financial
- cash_sessions
- cash_book_entries
- vouchers
- expenses
- expense_categories
- reconciliations

### 5.8 Reporting and operations
- report_runs
- backup_logs
- restore_logs
- sync_logs
- error_logs
- device_profiles
- app_settings

## 6. Required Page/Form Catalog

Authentication:
- Login
- Change Password
- User Profile

Admin and setup:
- Users
- Roles and Permissions
- Branches
- Device Profiles
- Settings

Operations:
- Dashboard
- POS Billing
- Held Bills
- Reprint Search
- Products
- Categories
- Departments
- Stock Overview
- Stock Adjustment
- Stock Transfer
- Wastage
- Customers
- Credit Collection
- Suppliers
- Purchases
- GRN
- Purchase Returns
- Sales Returns
- Production Batch
- GIN
- GPN
- Financial Cash Book
- Expenses
- Vouchers
- Reports
- Backup/Restore
- Activity Logs

## 7. Key Workflow Definitions

### Workflow A: Counter Billing
1. Cashier starts shift.
2. Scan/search products into cart.
3. Update qty, apply allowed discount.
4. Choose payment (cash/credit/mixed).
5. Save sale transaction (single DB transaction).
6. Write stock movement out lines.
7. Print receipt and trigger drawer if cash involved.
8. Update dashboard metrics.

### Workflow B: Purchase to Stock (GRN)
1. Enter or import supplier purchase details.
2. Receive items through GRN.
3. Validate batch/expiry and quantities.
4. Post GRN and increment stock.
5. Update supplier ledger/payable.

### Workflow C: Production Cycle
1. Open production batch.
2. Issue materials through GIN.
3. Record output through GPN.
4. Capture wastage and optional costs.
5. Post stock updates and finalize batch.

### Workflow D: Sales Return
1. Locate original invoice.
2. Select items and reason.
3. Choose refund or credit note.
4. Post return and increment stock.
5. Print return acknowledgement.

### Workflow E: Day-End Close
1. Cashier submits closing request.
2. System calculates expected cash.
3. Enter counted cash and variance reason.
4. Manager approves/rejects.
5. Freeze day summary, create backup point.

## 8. Luxury UI/UX Design System (JavaFX)

Visual style:
- Premium neutral palette with warm accent tones
- Subtle gradient backgrounds and depth cards
- Strong hierarchy typography and whitespace
- Icon-driven left sidebar + top quick actions

Component system:
- MetricCard, AlertCard, ShortcutTile
- SmartTable with server-side pagination filters
- EntityForm with inline validation and keyboard traversal
- Sticky totals panel on billing screen

Interaction standards:
- Keyboard-first in billing and search screens
- Maximum 2 clicks for common cashier actions
- No blocking UI during report export/backup (background tasks)

Suggested theme tokens:
- color-bg-main: #F7F5F2
- color-surface: #FFFFFF
- color-primary: #0E6B5D
- color-accent: #C59A3D
- color-danger: #B42318
- radius-card: 16px
- shadow-card: 0 8px 24px rgba(17, 24, 39, 0.12)

## 9. Sri Lankan Market Readiness Checklist

Localization and business practices:
- Bilingual receipts (English/Sinhala), Tamil-ready extension point
- LKR currency formatting and rounding rules
- Branch invoice prefix pattern (e.g., CMB-, KDY-, GAL-)
- Graceful operation under unstable internet (offline-first branch)
- Configurable tax layer to support local regulatory updates

Operational readiness:
- Cash-heavy and credit-heavy flow support
- High SKU grocery + weighted item support
- Bakery/production conversion support with batches
- Supplier and customer ledger visibility for daily reconciliation

## 10. Suggested Folder Structure

src/main/java/com/smartpos/
- App.java
- Launcher.java
- bootstrap/
- config/
- presentation/
  - auth/
  - dashboard/
  - billing/
  - inventory/
  - customers/
  - suppliers/
  - purchases/
  - production/
  - financial/
  - reports/
  - settings/
  - common/
- application/
  - usecase/
  - dto/
  - mapper/
- domain/
  - model/
  - repository/
  - service/
- infrastructure/
  - persistence/
  - backup/
  - logging/
  - scheduler/
- integration/
  - printer/
  - scanner/
  - display/
  - scale/
  - sms/
  - sync/
- security/
  - auth/
  - rbac/
  - audit/
- reporting/
  - engine/
  - templates/

src/main/resources/
- db/migration/
- styles/
- i18n/
- reports/
- device-profiles/
- fxml/

## 11. Engineering Best Practices for Commercial Grade POS

- Keep billing and stock update path deterministic and highly tested.
- Never edit applied Flyway migrations; add a new migration for every schema/data fix.
- Use append-only ledgers for financial and stock-sensitive records.
- Gate risky operations behind permissions and optional maker-checker approval.
- Wrap hardware integrations behind interfaces with profile-based adapters.
- Add idempotent retry strategy for sync and backup jobs.
- Track every privileged action in immutable activity logs.
- Use feature flags for gradual module rollout branch by branch.

## 12. Phased Delivery Plan

Phase 1:
- Security, RBAC, users, dashboard, product/category/department base

Phase 2:
- POS billing, customer credit, supplier ledger, purchases + GRN

Phase 3:
- Inventory adjustments, transfers, returns, production GIN/GPN

Phase 4:
- Financial module, report engine, backup and restore

Phase 5:
- Hardware adapters, branch sync, performance and UAT hardening

## 13. Production Definition of Done

- All core workflows pass end-to-end testing with real data volume.
- Financial and stock reconciliation reports match transaction ledgers.
- Backup/restore drills pass in staging and pilot branch.
- Hardware matrix signed off: scanner, thermal printer, drawer, display, scale.
- Security checklist signed off: RBAC, audit trails, secret handling, logs.
- Pilot branch runs for 14+ business days with acceptable operational metrics.
