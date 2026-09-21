# SmartPOS Enterprise Blueprint (Sri Lanka Edition)

Version: 3.0  
Date: 2026-04-19  
Target: Grocery, Supermarket, Bakery, Production, Multi-branch Retail

## 1) Product Vision

SmartPOS is a premium, modern, desktop-first enterprise POS platform built in Java for Sri Lankan businesses. It supports high-volume cashier billing, stock control, production conversion, supplier and customer credit operations, financial reconciliation, compliance-grade audit trails, branch operations, and hardware integration.

Primary goals:
- Real-world speed at billing counters
- Strong stock and financial integrity
- Permission-safe enterprise operations
- Beautiful, luxury user experience
- Offline-first desktop reliability
- Cloud and VPN readiness for multi-branch expansion

## 2) Technology Choices (Recommended)

Core stack:
- Java 21 LTS
- JavaFX 21 (desktop UI)
- Maven
- MySQL 8.0+ (or MariaDB 10.6+)
- Flyway migrations
- HikariCP connection pooling
- jBCrypt password hashing
- SLF4J + Logback structured logging
- Jackson for JSON

Optional but valuable:
- Hibernate/JPA for selected modules, JDBC for performance-critical billing
- JasperReports or OpenHTMLToPDF for printable reports
- ZXing for barcode generation
- jSerialComm for weighing scale and customer display serial integrations
- JavaPOS/ESC-POS libraries for thermal printer and cash drawer control

Deployment:
- jpackage installers for Windows desktop rollout
- Automatic updater service per branch

## 3) Layered Architecture

Suggested package layout:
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
- Presentation: JavaFX pages, view models, validation UX
- Application: use-cases, orchestration, transaction boundaries
- Domain: business rules, aggregates, value objects
- Infrastructure: repositories, SQL, migration, backup, logging
- Integration: printers, scanner, scale, SMS, cloud sync

## 4) Complete Module Breakdown

### 4.1 Authentication and User Management
- Secure login with bcrypt and account lock policy
- RBAC with module-action permission matrix
- Roles: Admin, Cashier, Manager, Stock Keeper, Accountant, Production Manager, Branch Manager
- Password reset and password change flow
- Session policy: idle timeout and forced logout
- User activity timeline and sensitive-action approvals

### 4.2 Luxury Dashboard
- Today sales, gross margin estimate, transaction count
- Low stock and near-expiry alerts
- Pending customer credit collections
- Supplier dues and next due dates
- Expense today and cash status by shift
- Recent invoices and production batches
- One-click quick actions for Billing, Products, Stock, Customers, Suppliers, Production, Reports

### 4.3 Product Management
- Product CRUD with image upload
- SKU/unique code and barcode generation
- Name, department, category, unit, buying/selling prices
- Reorder level and opening stock
- Batch/lot and expiry tracking
- Active/inactive lifecycle status
- Fast search/filter/sort + pagination
- Barcode label print templates

### 4.4 Category and Department Management
- Category CRUD
- Department CRUD
- Product assignment and bulk reassignment tools

### 4.5 POS Billing
- Ultra-fast billing view with keyboard-first controls
- Barcode scanner and quick search
- Cart operations: add, qty edit, remove, price override (permissioned)
- Discount engine: line, bill, promo
- Cash invoice and credit invoice
- Hold/suspend and resume bill
- Auto invoice number generation with branch prefix
- Receipt reprint and void/reverse rules
- Sinhala and English receipt templates
- Thermal and dot-matrix print support
- Customer display support
- Cash drawer pulse support
- Wired weighing scale integration for weighted items

### 4.6 Customer Management
- Customer CRUD, mobile, address, loyalty tier
- Credit accounts and outstanding tracking
- Credit payment collection with receipt issue
- Purchase history timeline
- Loyalty points earn/redeem policies
- SMS reminders and thank-you notifications with company name

### 4.7 Supplier Management
- Supplier CRUD and contact records
- Opening balance and running ledger
- Supplier payment records and payment history
- Purchase history by supplier
- Search/filter by due balance, activity, status

### 4.8 Purchase and GRN
- Purchase order/invoice capture
- GRN workflow to receive stock
- Auto stock update on GRN post
- Purchase returns with reason and note
- Supplier payment posting
- Purchase invoice history and aging

### 4.9 Inventory and Stock
- Current stock snapshot by branch and batch
- Stock in, stock out, stock adjustment, wastage
- Batch and expiry-wise controls
- Low stock alerts
- Opening stock migration entry
- Inter-branch stock transfer
- Transfer to production raw-material pool
- Full stock movement ledger with references

### 4.10 Production Management
- GIN (Goods Issued Note) for raw material issue
- GPN (Goods Produced Note) for finished goods intake
- Auto reduce raw materials and auto increase finished goods
- Production batch lifecycle
- Production wastage and variance capture
- Cost sheet (raw + labor + overhead) where enabled
- Production history and productivity analytics

### 4.11 Returns Management
- Sales returns with refund or credit note option
- Purchase returns with supplier credit handling
- Return reasons and controlled approval flow
- Automatic stock updates and return ledger history

### 4.12 Financial Module
- Cash vouchers and journal-like entries
- Expense categories and expense posting
- Day summary and cashier shift summary
- Cash book and daily cash in/out
- Opening account balances
- Supplier payment records
- Credit collection receipts and reconciliation

### 4.13 Reports Module (Detailed + 80+)
Design as a report catalog engine with filters, saved presets, print and PDF/CSV export.

Sales reports (16):
1. Daily sales summary
2. Daily sales detail
3. Monthly sales summary
4. Hourly sales trend
5. Cashier wise sales
6. Branch wise sales
7. Payment method summary
8. Discount analysis
9. Void/cancelled bills
10. Returned sales summary
11. Sales by department
12. Sales by category
13. Sales by product
14. Invoice register
15. Tax collected summary
16. Gross margin estimate

Inventory reports (16):
17. Current stock snapshot
18. Low stock list
19. Out-of-stock list
20. Reorder suggestion
21. Batch stock report
22. Expiry within 7/15/30/60 days
23. Stock valuation FIFO
24. Stock valuation weighted average
25. Stock movement history
26. Stock adjustment register
27. Wastage report
28. Inter-branch transfer report
29. Negative stock exception report
30. Production issue stock report
31. Production receipt stock report
32. Dead stock report

Purchase and supplier reports (14):
33. Purchase summary
34. Purchase detail register
35. GRN register
36. Purchase return register
37. Supplier outstanding summary
38. Supplier ledger
39. Supplier payment history
40. Supplier due aging
41. Top suppliers by value
42. Purchase by category
43. Purchase by product
44. Landed cost summary
45. Pending GRN report
46. Supplier credit note report

Customer and credit reports (12):
47. Customer list report
48. Customer ledger
49. Customer outstanding report
50. Credit aging report
51. Credit collection report
52. Customer payment receipt register
53. Loyalty points ledger
54. Loyalty redemption report
55. Top customers by revenue
56. Inactive customers report
57. New customers report
58. Customer return behavior report

Production reports (10):
59. GIN register
60. GPN register
61. Production batch summary
62. Production consumption vs output
63. Production wastage report
64. Production cost by batch
65. Finished goods yield report
66. Raw material variance report
67. Production downtime notes
68. Production profitability estimate

Financial reports (14):
69. Daily cash book
70. Cash in/cash out report
71. Expense summary by category
72. Expense detail register
73. Cashier shift settlement report
74. Branch cash position report
75. Supplier payment summary
76. Credit receipt summary
77. Voucher register
78. Day-end reconciliation report
79. Monthly P&L summary
80. Gross profit summary
81. Operating margin summary
82. Exception and discrepancy report

Operations and compliance reports (8):
83. User activity audit log
84. Permission change log
85. Login success/failure report
86. Data backup history
87. Restore operation log
88. Device status log
89. API/sync job status
90. System error and warning digest

### 4.14 Multi-branch / Cloud / VPN Ready
- Branch master and branch-level stock ownership
- Branch-specific counters, printers, and users
- Inter-branch transfer with approval
- Branch-wise invoice sequences and reports
- Sync architecture: local branch DB + central consolidation service
- VPN/cloud gateway for secure cross-branch data sync

### 4.15 Backup and Security
- Encrypted backup files with retention policies
- Scheduled automatic backup (local and optional cloud destination)
- Manual backup and restore UI
- Point-in-time restore strategy via transaction logs where possible
- Structured error logging, tamper-evident audit logs
- Input validation, SQL injection-safe access layer, least privilege DB user

### 4.16 Hardware Integration
- Barcode scanner as keyboard wedge (default)
- Thermal printer ESC/POS profiles
- Dot-matrix printable invoice layout profiles
- Cash drawer open pulse from receipt printer
- Customer display via serial/USB protocol adapter
- Wired weighing scale adapter (including Avery Berkel FX-50 profile)
- Hardware diagnostics screen and test print/tools

### 4.17 Settings
- Business profile and invoice branding
- Tax and discount settings
- Printer profiles and routing rules
- Language settings (English/Sinhala/Tamil-ready)
- Backup schedules and destinations
- SMS provider configuration
- Loyalty configuration
- Branch setup and sequence rules

## 5) Core Database Design

Database naming suggestion:
- smartpos_core (single branch)
- smartpos_hub + branch databases (multi-branch)

### 5.1 Master Tables
- branches
- users
- roles
- permissions
- role_permissions
- user_roles
- user_permission_overrides
- departments
- categories
- units
- expense_categories
- payment_methods
- return_reasons
- device_profiles
- app_settings

### 5.2 Product and Stock Tables
- products
- product_images
- product_barcodes
- product_batches
- stock_balances
- stock_movements
- stock_adjustments
- stock_wastage
- stock_transfers
- transfer_items
- reorder_rules

### 5.3 Sales Tables
- sales
- sale_items
- sale_payments
- sale_holds
- sale_returns
- sale_return_items
- credit_notes
- invoices_sequence

### 5.4 Customer and Credit Tables
- customers
- customer_addresses
- customer_credit_accounts
- customer_credit_transactions
- customer_loyalty_accounts
- customer_loyalty_transactions
- customer_receipts

### 5.5 Supplier and Purchase Tables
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

### 5.6 Production Tables
- production_batches
- gin_headers
- gin_items
- gpn_headers
- gpn_items
- production_cost_lines
- production_wastage

### 5.7 Financial Tables
- cash_sessions
- cash_book_entries
- vouchers
- expenses
- journal_entries (optional for advanced accounting)
- reconciliations

### 5.8 Reporting and Audit Tables
- report_runs
- audit_logs
- login_audit
- backup_logs
- restore_logs
- sync_logs
- error_logs

### 5.9 Essential Relationship Rules
- Every transactional table carries branch_id and created_by
- Every stock-impacting transaction writes stock_movements
- Sales, returns, GRN, GIN, GPN update stock atomically in one DB transaction
- Credit and cash ledgers are append-only (no destructive updates)
- Audit log for create/update/delete and permission changes

## 6) Page and Form List

Authentication:
- Login
- Change Password
- Forgot/Reset Password (admin flow)

Admin and setup:
- User Management
- Role and Permission Matrix
- Branch Management
- Device and Printer Setup
- Global Settings

Operations:
- Dashboard
- POS Billing
- Held Bills
- Reprint/Invoice Search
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
- Production Batches
- GIN
- GPN
- Financial Cash Book
- Expenses
- Vouchers
- Reports Catalog
- Backup and Restore
- Activity Logs

## 7) Key Workflows

### 7.1 Fast POS Sale
1. Cashier login and shift open
2. Scan/search items and build cart
3. Apply permitted discounts
4. Choose payment method (cash/credit/card)
5. Save sale transaction atomically
6. Write stock movement out
7. Print receipt and optionally open cash drawer
8. Update dashboard and cashier shift totals

### 7.2 Purchase to GRN
1. Create purchase document
2. Receive goods using GRN
3. Validate quantities and batch/expiry
4. Post GRN and update stock balances
5. Record supplier payable entries

### 7.3 Production Cycle
1. Create production batch
2. Issue raw materials via GIN
3. Produce finished goods via GPN
4. Record wastage and cost lines
5. Post stock updates and batch yield metrics

### 7.4 Sales Return
1. Load original invoice
2. Select return items and reason
3. Choose refund or credit note
4. Post return and stock increase
5. Print return receipt/credit note

### 7.5 Day-End Financial Close
1. Cashier close request
2. Count cash and reconcile expected vs actual
3. Record expenses and voucher adjustments
4. Supervisor approval for close
5. Generate day summary and archive backup snapshot

## 8) Folder Structure Suggestion

src/main/java/com/smartpos/
- SmartPosApplication.java
- bootstrap/
- config/
- presentation/
  - common/
  - auth/
  - dashboard/
  - pos/
  - inventory/
  - purchases/
  - customers/
  - suppliers/
  - production/
  - financial/
  - reports/
  - settings/
- application/
  - usecase/
  - dto/
  - mapper/
- domain/
  - model/
  - service/
  - repository/
  - event/
- infrastructure/
  - db/
  - repository/
  - backup/
  - logging/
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
- fxml/
- styles/
- i18n/
- reports/
- device-profiles/

## 9) UI/UX System for Luxury Desktop Experience

Visual direction:
- Premium neutral palette with strong contrast
- Rich card elevations and spacious layouts
- High legibility typography for long-hour counter usage
- Icon-led sidebar and context-aware quick actions

UX rules:
- Keyboard-first billing (minimal mouse dependency)
- Large touch-friendly targets on billing screen
- Sticky totals and payment panel
- Inline validation and no ambiguous error messages
- Fast filtered tables with pagination and export

Performance UX:
- Lazy load large tables
- Background tasks for heavy reports and exports
- Optimistic UI updates with rollback notifications

## 10) Non-Functional Requirements

- P95 billing item-add latency: under 120 ms on branch LAN
- Bill print start time: under 2 seconds
- 99.9% local availability during branch operating hours
- Full auditability of financial and stock-affecting actions
- Backup validation job with restore test schedule

## 11) Commercial Build Best Practices

- Keep billing path simple, deterministic, and highly tested
- Use migration-first DB evolution; never alter applied migration history
- Isolate hardware drivers behind interfaces and profile adapters
- Use append-only ledgers for money and stock critical records
- Implement idempotent sync jobs for multi-branch reliability
- Add feature flags for phased rollout by module
- Define branch onboarding checklist and UAT scripts

## 12) Implementation Roadmap

Phase A (Weeks 1-3):
- Security, RBAC, users, branch model, baseline products and categories

Phase B (Weeks 4-6):
- POS billing, receipts, customer and supplier ledgers, purchase + GRN

Phase C (Weeks 7-9):
- Stock adjustments, transfers, returns, production GIN/GPN

Phase D (Weeks 10-12):
- Financial module, advanced reports catalog, backup/restore automation

Phase E (Weeks 13-14):
- Hardware adapters, multi-branch sync, performance hardening, UAT

## 13) Definition of Done for Production Readiness

- All critical modules pass integration and regression tests
- Core reports reconciled against transactional data
- Backup and restore drill passed in staging and branch pilot
- Hardware test matrix signed off (scanner, printer, drawer, scale, display)
- Security checklist completed (RBAC, audit, secrets, transport)
- Pilot branch successfully runs for at least 14 days before wider rollout
