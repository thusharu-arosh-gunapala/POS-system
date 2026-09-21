# SmartPOS Pro Desktop

Professional JavaFX desktop POS system with inventory, stock conversion/repacking, role-based access, and reporting.

## Architecture and implementation guide
- `docs/ENTERPRISE_IMPLEMENTATION_GUIDE.md` - Complete enterprise blueprint with module breakdown, class structure, database design, forms/pages, workflows, UI/UX standards, and delivery phases.

## Stack
- Java 21
- JavaFX 21
- MySQL 8
- Hibernate ORM 6
- Flyway migrations
- JasperReports

## Run
1. Create MySQL database: `smartpos`.
2. Configure DB credentials in `src/main/resources/application.properties`.
3. Start app:
   - `mvn clean javafx:run`

On startup, Flyway automatically executes migrations from `src/main/resources/db/migration`.

## Key folders
- `src/main/java/com/smartpos/security`: auth and permissions
- `src/main/java/com/smartpos/inventory`: stock and conversion engine
- `src/main/resources/db/migration`: schema and seed SQL

## Included deliverables
- Full MySQL schema
- Seed users/roles/permissions
- Permission-based JavaFX shell/sidebar with dynamic module pages
- Hibernate-backed repositories for inventory, stock movement, and conversion
- Stock purchase/sale/conversion engine with rollback-safe update and void logic
- Flyway startup migration integration
