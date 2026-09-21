# SmartPOS Pro Blueprint

## 1. Project title
SmartPOS Pro: Desktop POS, Inventory, and Stock Conversion Management System

## 2. System overview
Desktop JavaFX application with secure login, role and page-level authorization, fast POS billing, inventory control, and product-to-product conversion/repacking.

## 3. Recommended stack
- Java 21, JavaFX 21
- MySQL 8
- Hibernate ORM
- Flyway migrations
- JasperReports
- BCrypt for password hashing

## 4. Main modules
- Dashboard
- Authentication and user access control
- Products and categories
- Suppliers and customers
- POS billing and sales history
- Purchases
- Stock management and movement logs
- Conversion rules and stock conversion
- Reports
- Settings

## 5. Functional requirements
- Secure login/logout with active status checks
- Admin creates users, assigns roles, custom page permissions, and action permissions
- Permission-aware sidebar that only renders allowed pages
- POS billing: add to cart, quantity updates, discounts, multi-payment, receipt print/reprint
- Purchase entries increase stock
- Sales decrease stock
- Conversion deducts source and increases target stock atomically
- Edit/void conversion executes rollback and replay logic safely
- All stock changes produce movement audit logs

## 6. Roles and permissions
- ADMIN: full access
- MANAGER: dashboard and reports
- CASHIER: POS and customer handling
- STOCK_KEEPER: products, purchases, stock operations
- PACKAGING_OFFICER: conversion rules and conversion execution

Effective authorization model:
- Role permission grant
- User-level allow/deny override
- Deny always wins

## 7. Database tables and relationships
See migration SQL files for complete normalized schema:
- V1 schema: all business tables with foreign keys and indexes
- V2 seed: roles, permissions, role mappings, admin user, starter products, conversion rules

## 8. Stock conversion and automatic deduction workflow
Given source bulk and target packet products:
1. Validate positive quantities and ratio
2. Validate source stock availability
3. Deduct source stock
4. Add target stock
5. Save conversion record
6. Write stock movement logs for source out and target in
7. Commit transaction

Edit conversion:
- Reverse old movement first
- Validate and apply new movement
- Save edited conversion and movement logs

Void conversion:
- Reverse source and target impact
- Mark conversion as voided
- Save reversal movement logs

## 9. Main desktop UI pages
- Login
- Dashboard
- POS Billing
- Sales History
- Products
- Categories
- Suppliers
- Customers
- Purchases
- Stock Overview
- Conversion Rules
- Stock Conversion
- Users
- Reports
- Settings

## 10. Folder structure
- src/main/java/com/smartpos/app and security
- src/main/java/com/smartpos/presentation
- src/main/java/com/smartpos/presentation/modules
- src/main/java/com/smartpos/inventory/model
- src/main/java/com/smartpos/inventory/repository
- src/main/java/com/smartpos/inventory/service
- src/main/java/com/smartpos/infrastructure/persistence/entity
- src/main/java/com/smartpos/infrastructure/persistence/repository
- src/main/java/com/smartpos/infrastructure/db
- src/main/resources/db/migration
- src/main/resources/styles

## Implementation status
- Flyway migration is wired at app startup via `DatabaseInitializer`.
- Hibernate SessionFactory and transaction manager are wired.
- Inventory repositories have concrete Hibernate implementations.
- Sidebar module buttons render real JavaFX pages for key modules.

## 11. Development steps
1. Confirm scope and permission matrix
2. Apply DB migrations
3. Integrate real Hibernate repositories
4. Complete each module UI with validation and dialogs
5. Add Jasper reports and PDF export
6. Add tests for stock and conversion edge cases
7. Package installer with jpackage

## 12. Optional advanced features
- Barcode scanner input support
- ESC/POS receipt printer profile support
- Multi-branch stock partitioning
- Approval workflow for manual stock adjustments
- Scheduled backup and restore automation
