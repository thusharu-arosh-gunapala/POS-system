# Grocery POS Complete Master Specification (Sri Lanka)

Version: 1.0
Date: 2026-04-20
Target Platform: Java Desktop (JavaFX)

## 1. Full Module Breakdown

### 1.1 Authentication and User Roles
- Secure login/logout
- Password policy and reset/change password
- Role-based access control (RBAC)
- Permission override per user
- Login audit and user activity logs
- Session timeout and account lock policy

### 1.2 Dashboard
- Sales KPIs (today/week/month)
- Low stock and near-expiry alerts
- Pending credit collections
- Supplier dues snapshot
- Expense and cash summaries
- Quick actions for billing and operations

### 1.3 Product Management
- Product CRUD
- SKU and barcode support
- Product image support
- Unit, category, department mapping
- Cost/selling prices and margins
- Reorder level and stock rules
- Active/inactive lifecycle

### 1.4 Category and Department Management
- Category CRUD
- Department CRUD
- Product grouping and analytics mapping

### 1.5 POS Billing
- Fast billing screen (keyboard-first)
- Barcode scan + product search
- Cart operations and quantity updates
- Discounts and payment split
- Cash and credit invoices
- Hold/resume bills
- Receipt reprint
- Sinhala/English print templates

### 1.6 Customer Management
- Customer CRUD
- Credit account and due tracking
- Customer receipts for credit collection
- Purchase history
- Loyalty profile and points
- SMS notifications

### 1.7 Supplier Management
- Supplier CRUD
- Supplier opening balances
- Supplier due tracking and ledger
- Supplier payments and payment history
- Purchase history by supplier

### 1.8 Purchase Management
- Purchase entry
- GRN (Goods Received Note)
- Purchase invoice tracking
- Purchase returns
- Supplier payment posting

### 1.9 Inventory / Stock Management
- Current stock and stock ledger
- Batch/lot tracking
- Expiry and near-expiry handling
- Stock adjustment
- Wastage handling
- Stock transfer (branch and department)

### 1.10 Returns Management
- Sales returns
- Purchase returns
- Return reasons and approval flow
- Refund and credit-note flow
- Stock auto-adjustment from returns

### 1.11 Financial Management
- Cash book
- Cash in / cash out
- Expense management
- Voucher management
- Profit and cashflow summaries

### 1.12 Cashier Shift Management
- Opening cash request
- Open approval by authorized person
- Closing cash request
- Close approval by authorized person
- Short/over calculations

### 1.13 Production Management
- GIN (issue raw materials)
- GPN (produce finished goods)
- Recipe/BOM-ready model
- Raw material consumption
- Production batches and wastage

### 1.14 Loyalty Management
- Points earn rules
- Redemption rules
- Loyalty transaction logs
- Customer loyalty reporting

### 1.15 Branch / Multi-Location Support
- Branch master setup
- Branch-wise inventory and invoices
- Inter-branch transfers
- Branch-wise analytics and reporting

### 1.16 Settings and Security
- Business profile
- Invoice and print settings
- Backup and restore settings
- Device settings (scanner, printer, scale)
- SMS and loyalty settings

### 1.17 Reports Module
- 100 standard reports
- Filters, scheduling, exports, print-ready templates
- Role-based report access

## 2. Full Feature List

### Core Retail Features
- SKU and barcode-based product control
- Cash and credit billing
- Hold/resume invoices
- Tax/discount configuration
- Invoice numbering by branch

### Inventory Features
- Opening stock import
- Batch and expiry tracking
- Reorder alerts
- Stock movement history
- Negative stock protection

### Procurement Features
- Purchase invoices
- GRN posting
- Purchase returns
- Supplier ledger and payment tracking

### Credit and Collection Features
- Customer credit limits
- Credit sales
- Collection receipts
- Due aging analysis

### Production Features
- Raw material issue (GIN)
- Produced goods receipt (GPN)
- Production wastage and yield tracking

### Cash and Finance Features
- Cash register open/close approvals
- Day summary
- Cash book and expenses
- Voucher control

### Hardware Features
- Barcode scanner (keyboard wedge)
- Thermal and dot-matrix printer support
- Cash drawer pulse support
- Customer display integration
- Weighing scale integration

### Resilience and Security Features
- Flyway migration governance
- Audit trails for sensitive actions
- Scheduled backups and manual restore
- Error logs and monitoring
- VPN/cloud-ready integration boundaries

## 3. Database Tables

## 3.1 Security and Identity
- users
- roles
- permissions
- role_permissions
- user_permissions
- user_activity_logs
- login_audit
- sessions

## 3.2 Organization and Branch
- branches
- branch_counters
- branch_devices
- branch_sequences

## 3.3 Product and Catalog
- departments
- categories
- units
- products
- product_images
- product_barcodes
- product_batches
- product_prices

## 3.4 Inventory and Stock
- stock_balances
- stock_movements
- stock_adjustments
- stock_wastage
- stock_transfers
- stock_transfer_items
- reorder_rules

## 3.5 Sales and POS
- sales
- sale_items
- sale_payments
- held_sales
- held_sale_items
- credit_notes
- invoice_sequences

## 3.6 Customer and Loyalty
- customers
- customer_addresses
- customer_credit_accounts
- customer_credit_transactions
- customer_receipts
- loyalty_accounts
- loyalty_transactions

## 3.7 Supplier and Purchase
- suppliers
- supplier_opening_balances
- supplier_ledgers
- supplier_payments
- purchases
- purchase_items
- grn_headers
- grn_items
- purchase_returns
- purchase_return_items

## 3.8 Returns
- sales_returns
- sales_return_items
- purchase_returns
- purchase_return_items
- return_reasons
- refunds

## 3.9 Financial and Cashier Shift
- cash_register
- cash_sessions
- cash_book_entries
- expenses
- expense_categories
- vouchers
- journal_entries
- reconciliations

## 3.10 Production
- production_batches
- production_formulas
- gin_headers
- gin_items
- gpn_headers
- gpn_items
- production_wastage
- production_cost_lines

## 3.11 Reporting and System Ops
- report_catalog
- report_runs
- backup_logs
- restore_logs
- error_logs
- sync_logs
- app_settings
- device_profiles

## 3.12 Key Relationships
- users.role_id -> roles.id
- role_permissions.role_id -> roles.id
- role_permissions.permission_id -> permissions.id
- sales.customer_id -> customers.id
- sale_items.sale_id -> sales.id
- sale_items.product_id -> products.id
- purchase_items.purchase_id -> purchases.id
- stock_movements.product_id -> products.id
- stock_movements.ref_type/ref_id -> transactional references
- all transactional tables include created_by + branch_id

## 4. UI Page Structure

## 4.1 Authentication Pages
- Login
- Change Password
- Forgot/Reset Password (admin flow)

## 4.2 Main Shell
- Sidebar with icons
- Top bar with session/user/context
- Quick action toolbar

## 4.3 Operations Pages
- Dashboard
- POS Billing
- Held Bills
- Invoice Reprint / Search
- Products
- Categories
- Departments
- Customers
- Suppliers
- Purchases
- GRN
- Stock Overview
- Stock Adjustment
- Wastage
- Stock Transfer
- Sales Returns
- Purchase Returns
- Financial Dashboard
- Cash Book
- Expenses
- Vouchers
- Cashier Shift Approval
- Production Batch
- GIN
- GPN
- Loyalty
- Reports Catalog
- Branch Management
- Settings
- Backup / Restore
- Activity Logs

## 5. Workflow Explanation

## 5.1 Credit Billing Workflow
1. Cashier selects customer.
2. Items added to cart and validated.
3. Credit eligibility and limit check.
4. Invoice posted as credit sale.
5. Customer credit account updated.
6. Receipt printed and ledger entry created.

## 5.2 GRN Workflow
1. Purchase invoice recorded.
2. GRN created with received quantities and batch/expiry.
3. Validation of product and unit.
4. Stock balances incremented.
5. Stock movement ledger written.
6. Supplier ledger updated.

## 5.3 GIN Workflow
1. Production batch selected.
2. Raw materials issued to production.
3. GIN posted with quantities.
4. Raw material stock reduced.
5. Production consumption log recorded.

## 5.4 GPN Workflow
1. Finished goods batch registered.
2. Produced quantity and batch entered.
3. GPN posted.
4. Finished goods stock increased.
5. Production yield and cost lines updated.

## 5.5 Sales Return Workflow
1. Original invoice selected.
2. Return items and reason entered.
3. Approval path applied (if required).
4. Refund or credit-note action performed.
5. Stock adjusted and return ledger written.

## 5.6 Expense Workflow
1. Expense entered by cashier/authorized user.
2. Category and amount validation.
3. Optional approval for large expenses.
4. Cash book entry posted.
5. Expense analytics updated.

## 5.7 Cashier Shift Workflow
1. Cashier submits opening amount.
2. Authorized person approves opening request.
3. Cashier performs sales.
4. Cashier submits closing amount.
5. Authorized person approves/rejects closing request.
6. Shift summary and short/over report generated.

## 5.8 Stock Movement Workflow
1. Any stock-affecting event occurs (sale/purchase/return/adjustment/production/transfer).
2. Stock balances updated transactionally.
3. Stock movement ledger entry appended.
4. Audit trail created.

## 6. Report Module Design (100 Reports)

## 6.1 Sales Reports
1. Daily Sales Report
2. Weekly Sales Report
3. Monthly Sales Report
4. Yearly Sales Report
5. Date Range Sales Report
6. Sales Summary Report
7. Detailed Sales Report
8. Invoice-wise Sales Report
9. Item-wise Sales Report
10. Product-wise Sales Report
11. Category-wise Sales Report
12. Department-wise Sales Report
13. Cashier-wise Sales Report
14. Branch-wise Sales Report
15. Payment Method-wise Sales Report
16. Cash Sales Report
17. Credit Sales Report
18. Discount-wise Sales Report
19. Hourly Sales Report
20. Top Selling Products Report

## 6.2 Product Reports
21. Product Master List Report
22. Product Price List Report
23. Product Barcode List Report
24. Active Products Report
25. Inactive Products Report
26. Product-wise Profit Report
27. Product-wise Margin Report
28. Fast Moving Products Report
29. Slow Moving Products Report
30. Non-Moving Products Report

## 6.3 Inventory / Stock Reports
31. Current Stock Report
32. Stock Summary Report
33. Detailed Stock Report
34. Stock Valuation Report
35. Opening Stock Report
36. Closing Stock Report
37. Stock Movement Report
38. Stock Ledger Report
39. Low Stock Report
40. Out of Stock Report
41. Overstock Report
42. Stock Adjustment Report
43. Wastage Report
44. Batch-wise Stock Report
45. Expired Stock Report
46. Near Expiry Stock Report
47. Branch-wise Stock Report
48. Transfer Stock Report
49. Inter-Branch Stock Transfer Report
50. Dead Stock Report

## 6.4 Purchase Reports
51. Daily Purchase Report
52. Monthly Purchase Report
53. Supplier-wise Purchase Report
54. Product-wise Purchase Report
55. Purchase Invoice Report
56. Purchase Return Report
57. GRN Summary Report
58. GRN Detailed Report
59. Pending GRN Report
60. Last Purchase Price Report

## 6.5 Supplier Reports
61. Supplier Master List Report
62. Supplier Ledger Report
63. Supplier Account Balance Report
64. Supplier Outstanding Report
65. Supplier Payment Report
66. Supplier Payment History Report
67. Supplier Return Report
68. Supplier Due Aging Report

## 6.6 Customer Reports
69. Customer Master List Report
70. Customer Purchase History Report
71. Customer Credit Balance Report
72. Customer Payment Collection Report
73. Customer Statement Report
74. Loyalty Points Report
75. Loyalty Redemption Report
76. Customer Due Aging Report

## 6.7 Returns Reports
77. Sales Return Summary Report
78. Sales Return Detailed Report
79. Purchase Return Summary Report
80. Purchase Return Detailed Report
81. Return Reason Analysis Report
82. Refund Report

## 6.8 Financial Reports
83. Cash Book Report
84. Daily Cash Summary Report
85. Cash In Report
86. Cash Out Report
87. Expense Summary Report
88. Expense Category-wise Report
89. Profit Summary Report
90. Profit and Loss Report
91. Credit Collection Report
92. Cash Flow Report

## 6.9 Cashier / Shift Reports
93. Cashier Shift Summary Report
94. Cashier Opening Balance Report
95. Cashier Closing Balance Report
96. Cashier Short/Over Report

## 6.10 Production Reports
97. Production Summary Report
98. Raw Material Consumption Report
99. GIN Detailed Report
100. GPN Detailed Report

## 6.11 Report Engine Features
- Report filters: date range, branch, cashier, category, supplier, customer
- Export: PDF, Excel, CSV
- Print templates with branding and bilingual support
- Saved filters and scheduled runs
- Role-based report access

## 7. Role and Permission Structure

## 7.1 Standard Roles
- Admin
- Manager
- Cashier
- Stock Keeper
- Accountant
- Production Manager
- Branch Manager

## 7.2 Permission Model
- Module page permissions (module:view)
- Action permissions (module:add, module:edit, module:delete, module:approve, module:print, module:export)
- Report permissions (report:view, report:export, report:print)
- User-specific allow/deny overrides
- Deny precedence over allow

## 7.3 Sensitive Approval Permissions
- petty_cash:approve
- petty_cash:approve_close
- returns:approve
- expenses:approve
- vouchers:approve
- stock:adjust_approve

## 7.4 Access Policy Example
- Cashier:
  - Allow: pos:view, pos:sell, sales:view, customers:view, customers:add, customers:edit
  - Deny: users:edit, settings:edit, financial:approve actions
- Manager:
  - Broad read and approval rights
- Admin:
  - Full control

## 8. Best Architecture Recommendation

## 8.1 Recommended Stack
- Java 21 LTS
- JavaFX 21
- Maven
- MySQL 8+
- Flyway
- Hibernate + JDBC hybrid
- HikariCP
- SLF4J + Logback
- JasperReports (or equivalent)

## 8.2 Architectural Style
- Layered modular architecture:
  - presentation
  - application
  - domain
  - infrastructure
  - integration
  - security
  - reporting
- Transaction-safe inventory and finance updates
- Append-only logs for cash and stock ledgers
- Interface-based adapters for devices/integrations

## 8.3 Non-Functional Targets
- Fast billing latency under real load
- Recoverable from network interruptions
- Strict auditability
- Backup and restore reliability
- Easy branch rollout and centralized governance

## 9. Suggested Implementation Plan

## Phase 0: Foundation (Week 1-2)
- Core architecture setup
- DB schema baseline + Flyway
- Login, RBAC, shell UI

## Phase 1: Retail Core (Week 3-6)
- Products/categories/departments
- POS billing and invoice print
- Customers/suppliers

## Phase 2: Inventory and Procurement (Week 7-9)
- Purchases, GRN, stock ledger
- Stock adjustment, transfer, wastage

## Phase 3: Credit, Returns, Cashier Shift (Week 10-12)
- Credit billing and collection receipts
- Sales/purchase returns
- Cashier open/close approval workflow

## Phase 4: Financial and Production (Week 13-15)
- Cash book, vouchers, expenses
- Production (GIN/GPN)

## Phase 5: Reports and Analytics (Week 16-18)
- 100-report catalog
- Export and print templates

## Phase 6: Multi-Branch, Security, Backup (Week 19-20)
- Branch operations and transfer governance
- Backup/restore and monitoring
- Security hardening

## Phase 7: UAT and Rollout (Week 21-22)
- Pilot branch run
- Performance tuning
- SOPs, training, production release

## Delivery Output Checklist
- Full module implementation
- 100 reports available
- Role and permission matrix finalized
- Device integration baseline complete
- Documentation and handover complete
