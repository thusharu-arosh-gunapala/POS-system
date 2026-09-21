package com.smartpos.presentation.modules;

import com.smartpos.infrastructure.persistence.HibernateUtil;
import com.smartpos.infrastructure.persistence.HibernateSessionContext;
import com.smartpos.inventory.service.InventoryService;
import com.smartpos.inventory.service.command.AdjustmentStockCommand;
import com.smartpos.inventory.service.command.PurchaseStockCommand;
import com.smartpos.inventory.service.command.SaleStockCommand;
import com.smartpos.inventory.service.command.VoidConversionCommand;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLIntegrityConstraintViolationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class HibernateModuleActionService implements ModuleActionService {
    private final InventoryService inventoryService;

    public HibernateModuleActionService(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Override
    public void addRecord(ModuleId moduleId, List<String> values, Long userId) {
        Long packedTargetProductId = null;
        BigDecimal packedQtyToConvert = BigDecimal.ZERO;

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                requirePermissionFor(session, userId, moduleId, "add");
                switch (moduleId) {
                    case PRODUCTS -> {
                        String requestedCode = values.get(0).trim();
                        String code = requestedCode;
                        if (code.isBlank()) {
                            code = generateNextProductCode(session);
                        }
                        String name = values.get(1).trim();
                        String barcodeInput = values.get(2).trim();
                        String categoryName = values.get(3).trim();
                        String productType = values.get(4).trim().toUpperCase();
                        String unit = values.get(5).trim();
                        BigDecimal costPrice = new BigDecimal(values.get(6));
                        BigDecimal sellingPrice = new BigDecimal(values.get(7));
                        BigDecimal minStock = new BigDecimal(values.get(8));
                        BigDecimal stock = new BigDecimal(values.get(9));
                        String linkedBulkCode = values.size() > 10 ? values.get(10).trim() : "";
                        BigDecimal ratio = values.size() > 11 && !values.get(11).isBlank()
                                ? new BigDecimal(values.get(11))
                                : BigDecimal.ONE;
                        String description = values.size() > 12 ? values.get(12).trim() : "";

                        validateProductMasterPayload(code, name, productType, unit, costPrice, sellingPrice, minStock,
                                stock);

                        String barcode = barcodeInput.isBlank() ? generateBarcode(session) : barcodeInput;
                        assertBarcodeUnique(session, barcode, code);

                        Long categoryId = categoryIdByName(session, categoryName);
                        Long productId = null;
                        boolean inserted = false;
                        int attempts = 0;
                        while (!inserted && attempts < 6) {
                            attempts++;

                            Number existingId = (Number) session.createNativeQuery(
                                    "SELECT id FROM products WHERE product_code = :code")
                                    .setParameter("code", code)
                                    .uniqueResult();
                            if (existingId != null) {
                                if (code.matches("^PRD\\d+$")) {
                                    code = generateNextProductCode(session);
                                    continue;
                                }
                                throw new IllegalArgumentException("Product code already exists: " + code);
                            }

                            BigDecimal openingStock = stock;
                            if ("PACKED".equals(productType) && stock.compareTo(BigDecimal.ZERO) > 0) {
                                openingStock = BigDecimal.ZERO;
                            }

                            try {
                                session.createNativeQuery(
                                        """
                                                INSERT INTO products
                                                (product_code, barcode, name, category_id, product_type, unit, cost_price, selling_price,
                                                 min_stock_level, current_stock, description, status)
                                                VALUES (:code, :barcode, :name, :categoryId, :type, :unit, :costPrice, :sellingPrice,
                                                        :minStock, :stock, :description, 'ACTIVE')
                                                """)
                                        .setParameter("code", code)
                                        .setParameter("barcode", barcode)
                                        .setParameter("name", name)
                                        .setParameter("categoryId", categoryId)
                                        .setParameter("type", productType)
                                        .setParameter("unit", unit)
                                        .setParameter("costPrice", costPrice)
                                        .setParameter("sellingPrice", sellingPrice)
                                        .setParameter("minStock", minStock)
                                        .setParameter("stock", openingStock)
                                        .setParameter("description", description.isBlank() ? null : description)
                                        .executeUpdate();
                                productId = productIdByCode(session, code);
                                inserted = true;
                            } catch (RuntimeException ex) {
                                if (code.matches("^PRD\\d+$") && isDuplicateKey(ex)) {
                                    code = generateNextProductCode(session);
                                    continue;
                                }
                                throw ex;
                            }
                        }

                        if (!inserted || productId == null) {
                            throw new IllegalStateException("Unable to generate a unique Product ID. Please retry.");
                        }

                        if ("PACKED".equals(productType) && stock.compareTo(BigDecimal.ZERO) > 0) {
                            packedTargetProductId = productId;
                            packedQtyToConvert = stock;
                        }

                        if ("PACKED".equals(productType)) {
                            Long sourceBulkId = requireBulkProductId(session, linkedBulkCode);
                            if (ratio.compareTo(BigDecimal.ZERO) <= 0) {
                                throw new IllegalArgumentException("Conversion ratio must be greater than zero.");
                            }
                            upsertConversionRuleForPacked(session, sourceBulkId, productId, ratio, userId);
                        } else {
                            deactivateConversionRulesForTarget(session, productId);
                        }
                    }
                    case STOCK -> {
                        String code = values.get(0).trim();
                        String name = values.get(1).trim();
                        String productType = values.get(2).trim().toUpperCase();
                        BigDecimal stock = new BigDecimal(values.get(3));
                        BigDecimal price = new BigDecimal(values.get(4));

                        validateProductPayload(code, name, productType, stock, price);

                        Number existingId = (Number) session.createNativeQuery(
                                "SELECT id FROM products WHERE product_code = :code")
                                .setParameter("code", code)
                                .uniqueResult();

                        if (existingId == null) {
                            BigDecimal openingStock = stock;
                            if ("PACKED".equals(productType) && stock.compareTo(BigDecimal.ZERO) > 0) {
                                openingStock = BigDecimal.ZERO;
                            }

                            session.createNativeQuery(
                                    """
                                            INSERT INTO products
                                            (product_code, name, product_type, unit, selling_price, cost_price, min_stock_level, current_stock, status)
                                            VALUES (:code, :name, :type, 'unit', :price, 0, 0, :stock, 'ACTIVE')
                                            """)
                                    .setParameter("code", code)
                                    .setParameter("name", name)
                                    .setParameter("type", productType)
                                    .setParameter("stock", openingStock)
                                    .setParameter("price", price)
                                    .executeUpdate();

                            if ("PACKED".equals(productType) && stock.compareTo(BigDecimal.ZERO) > 0) {
                                packedTargetProductId = productIdByCode(session, code);
                                packedQtyToConvert = stock;
                            }
                        } else {
                            if ("PACKED".equals(productType) && stock.compareTo(BigDecimal.ZERO) > 0) {
                                session.createNativeQuery(
                                        """
                                                UPDATE products
                                                SET name = :name,
                                                    product_type = :type,
                                                    selling_price = :price,
                                                    status = 'ACTIVE'
                                                WHERE product_code = :code
                                                """)
                                        .setParameter("code", code)
                                        .setParameter("name", name)
                                        .setParameter("type", productType)
                                        .setParameter("price", price)
                                        .executeUpdate();

                                packedTargetProductId = existingId.longValue();
                                packedQtyToConvert = stock;
                            } else {
                                session.createNativeQuery(
                                        """
                                                UPDATE products
                                                SET name = :name,
                                                    product_type = :type,
                                                    selling_price = :price,
                                                    current_stock = current_stock + :stock,
                                                    status = 'ACTIVE'
                                                WHERE product_code = :code
                                                """)
                                        .setParameter("code", code)
                                        .setParameter("name", name)
                                        .setParameter("type", productType)
                                        .setParameter("stock", stock)
                                        .setParameter("price", price)
                                        .executeUpdate();
                            }
                        }
                    }
                    case PRODUCTION -> createProduction(session, values, userId);
                    case CATEGORIES -> {
                        String categoryName = values.get(0).trim();
                        String description = values.get(1).trim();
                        String status = values.size() > 2 ? values.get(2).trim() : "ACTIVE";

                        if (categoryName.isBlank()) {
                            throw new IllegalArgumentException("Category name is required.");
                        }

                        Number existingId = (Number) session.createNativeQuery(
                                "SELECT id FROM categories WHERE name = :name LIMIT 1")
                                .setParameter("name", categoryName)
                                .uniqueResult();

                        if (existingId != null) {
                            throw new IllegalArgumentException("Category name already exists: " + categoryName);
                        }

                        session.createNativeQuery("""
                                INSERT INTO categories (name, description, status)
                                VALUES (:name, :description, :status)
                                """)
                                .setParameter("name", categoryName)
                                .setParameter("description", description.isBlank() ? null : description)
                                .setParameter("status", status)
                                .executeUpdate();
                    }
                    case SUPPLIERS -> {
                        String supplierCode = values.get(0).trim();
                        if (supplierCode.isBlank()) {
                            supplierCode = generateNextCode(session, "suppliers", "supplier_code", "SUP");
                        }
                        String supplierName = values.get(1).trim();
                        String companyName = values.size() > 2 ? values.get(2).trim() : "";
                        String phone = values.size() > 3 ? values.get(3).trim() : "";
                        String email = values.size() > 4 ? values.get(4).trim() : "";
                        String address = values.size() > 5 ? values.get(5).trim() : "";
                        String notes = values.size() > 6 ? values.get(6).trim() : "";
                        String status = values.size() > 7 ? values.get(7).trim() : "ACTIVE";

                        validateSupplierPayload(supplierCode, supplierName, phone, email);

                        Number existingCode = (Number) session.createNativeQuery(
                                "SELECT id FROM suppliers WHERE supplier_code = :code LIMIT 1")
                                .setParameter("code", supplierCode)
                                .uniqueResult();

                        if (existingCode != null) {
                            throw new IllegalArgumentException("Supplier code already exists: " + supplierCode);
                        }

                        session.createNativeQuery("""
                                INSERT INTO suppliers (supplier_code, name, phone, email, status)
                                VALUES (:code, :name, :phone, :email, :status)
                                """)
                                .setParameter("code", supplierCode)
                                .setParameter("name", supplierName)
                                .setParameter("phone", phone.isBlank() ? null : phone)
                                .setParameter("email", email.isBlank() ? null : email)
                                .setParameter("status", status)
                                .executeUpdate();
                    }
                    case CUSTOMERS -> {
                        String customerCode = values.get(0).trim();
                        if (customerCode.isBlank()) {
                            customerCode = generateNextCode(session, "customers", "customer_code", "CUS");
                        }
                        String customerName = values.get(1).trim();
                        String phone = values.size() > 2 ? values.get(2).trim() : "";
                        String email = values.size() > 3 ? values.get(3).trim() : "";
                        String address = values.size() > 4 ? values.get(4).trim() : "";
                        String status = values.size() > 5 ? values.get(5).trim() : "ACTIVE";

                        validateCustomerPayload(customerCode, customerName, phone, email);

                        Number existingCode = (Number) session.createNativeQuery(
                                "SELECT id FROM customers WHERE customer_code = :code LIMIT 1")
                                .setParameter("code", customerCode)
                                .uniqueResult();

                        if (existingCode != null) {
                            throw new IllegalArgumentException("Customer code already exists: " + customerCode);
                        }

                        session.createNativeQuery("""
                                INSERT INTO customers (customer_code, name, phone, email, address, status)
                                VALUES (:code, :name, :phone, :email, :address, :status)
                                """)
                                .setParameter("code", customerCode)
                                .setParameter("name", customerName)
                                .setParameter("phone", phone.isBlank() ? null : phone)
                                .setParameter("email", email.isBlank() ? null : email)
                                .setParameter("address", address.isBlank() ? null : address)
                                .setParameter("status", status)
                                .executeUpdate();
                    }
                    case CONVERSION_RULES -> {
                        Long sourceId = productIdByCode(session, values.get(0));
                        Long targetId = productIdByCode(session, values.get(1));
                        BigDecimal ratio = new BigDecimal(values.get(2));
                        String status = values.size() > 3 ? values.get(3).trim() : "ACTIVE";
                        String description = values.size() > 4 ? values.get(4).trim() : "";

                        validateConversionRulePayload(session, sourceId, targetId, ratio);

                        Number duplicateTarget = (Number) session.createNativeQuery("""
                                SELECT COUNT(*)
                                FROM conversion_rules
                                WHERE target_product_id = :targetId
                                  AND is_active = 1
                                """)
                                .setParameter("targetId", targetId)
                                .uniqueResult();
                        if ("ACTIVE".equalsIgnoreCase(status) && duplicateTarget != null
                                && duplicateTarget.longValue() > 0) {
                            throw new IllegalArgumentException(
                                    "One retail product can have only one ACTIVE conversion rule.");
                        }

                        session.createNativeQuery(
                                """
                                                INSERT INTO conversion_rules
                                        (source_product_id, target_product_id, source_qty_per_batch, target_qty_per_batch, ratio_decimal, is_active, description, created_by)
                                        VALUES (:sourceId, :targetId, :sourceQty, 1, :ratio, :active, :description, :userId)
                                                """)
                                .setParameter("sourceId", sourceId)
                                .setParameter("targetId", targetId)
                                .setParameter("sourceQty", ratio)
                                .setParameter("ratio", ratio)
                                .setParameter("active", "ACTIVE".equalsIgnoreCase(status) ? 1 : 0)
                                .setParameter("description", description.isBlank() ? null : description)
                                .setParameter("userId", userId)
                                .executeUpdate();
                    }
                    case USERS -> {
                        String fullName = values.get(0).trim();
                        String username = values.get(1).trim();
                        String email = values.size() > 2 ? values.get(2).trim() : "";
                        String password = values.size() > 3 ? values.get(3).trim() : "";
                        String phone = values.size() > 4 ? values.get(4).trim() : "";
                        String roleName = values.size() > 5 ? values.get(5).trim().toUpperCase() : "CUSTOM";
                        String status = values.size() > 6 ? values.get(6).trim().toUpperCase() : "ACTIVE";
                        String allowedCsv = values.size() > 7 ? values.get(7).trim() : "";
                        String deniedCsv = values.size() > 8 ? values.get(8).trim() : "";

                        validateUserPayload(fullName, username, email, password, roleName);

                        Number duplicate = (Number) session.createNativeQuery(
                                "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(:username)")
                                .setParameter("username", username)
                                .uniqueResult();
                        if (duplicate != null && duplicate.longValue() > 0) {
                            throw new IllegalArgumentException("Username already exists: " + username);
                        }

                        Long roleId = roleIdByName(session, roleName);
                        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());

                        session.createNativeQuery("""
                                INSERT INTO users
                                (username, full_name, email, phone, password_hash, role_id, is_active)
                                VALUES (:username, :fullName, :email, :phone, :passwordHash, :roleId, :isActive)
                                """)
                                .setParameter("username", username)
                                .setParameter("fullName", fullName)
                                .setParameter("email", email.isBlank() ? null : email)
                                .setParameter("phone", phone.isBlank() ? null : phone)
                                .setParameter("passwordHash", passwordHash)
                                .setParameter("roleId", roleId)
                                .setParameter("isActive", "ACTIVE".equals(status) ? 1 : 0)
                                .executeUpdate();

                        Number idResult = (Number) session
                                .createNativeQuery("SELECT id FROM users WHERE LOWER(username) = LOWER(:username)")
                                .setParameter("username", username)
                                .uniqueResult();
                        if (idResult == null) {
                            throw new IllegalStateException("Failed to resolve saved user id.");
                        }
                        syncUserPermissionOverrides(session, idResult.longValue(), allowedCsv, deniedCsv);
                    }
                    default -> throw new IllegalArgumentException("Unsupported add module: " + moduleId);
                }
                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }

        if (packedTargetProductId != null && packedQtyToConvert.compareTo(BigDecimal.ZERO) > 0) {
            inventoryService.createPackingConversion(
                    packedTargetProductId,
                    packedQtyToConvert,
                    userId,
                    "Manual packed stock add");
        }
    }

    @Override
    public void updateRecord(ModuleId moduleId, String key, List<String> values, Long userId) {
        Long packedTargetProductId = null;
        BigDecimal packedQtyToConvert = BigDecimal.ZERO;

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                requirePermissionFor(session, userId, moduleId, "edit");
                switch (moduleId) {
                    case PRODUCTS -> {
                        String code = key == null ? "" : key.trim();
                        String name = values.get(1).trim();
                        String barcodeInput = values.get(2).trim();
                        String categoryName = values.get(3).trim();
                        String productType = values.get(4).trim().toUpperCase();
                        String unit = values.get(5).trim();
                        BigDecimal costPrice = new BigDecimal(values.get(6));
                        BigDecimal sellingPrice = new BigDecimal(values.get(7));
                        BigDecimal minStock = new BigDecimal(values.get(8));
                        BigDecimal requestedStock = new BigDecimal(values.get(9));
                        String linkedBulkCode = values.size() > 10 ? values.get(10).trim() : "";
                        BigDecimal ratio = values.size() > 11 && !values.get(11).isBlank()
                                ? new BigDecimal(values.get(11))
                                : BigDecimal.ONE;
                        String description = values.size() > 12 ? values.get(12).trim() : "";

                        validateProductMasterPayload(code, name, productType, unit, costPrice, sellingPrice, minStock,
                                requestedStock);

                        String barcode = barcodeInput.isBlank() ? generateBarcode(session) : barcodeInput;
                        assertBarcodeUnique(session, barcode, code);
                        Long categoryId = categoryIdByName(session, categoryName);

                        Object row = session.createNativeQuery("""
                                SELECT id, current_stock
                                FROM products
                                WHERE product_code = :code
                                LIMIT 1
                                """)
                                .setParameter("code", code)
                                .uniqueResult();

                        if (row == null) {
                            throw new IllegalArgumentException("Product code not found: " + code);
                        }

                        Object[] cols = (Object[]) row;
                        Long productId = ((Number) cols[0]).longValue();
                        BigDecimal currentStock = new BigDecimal(cols[1].toString());

                        session.createNativeQuery("""
                                UPDATE products
                                SET barcode = :barcode,
                                    name = :name,
                                    category_id = :categoryId,
                                    product_type = :type,
                                    unit = :unit,
                                    cost_price = :costPrice,
                                    selling_price = :sellingPrice,
                                    min_stock_level = :minStock,
                                    description = :description,
                                    status = 'ACTIVE'
                                WHERE product_code = :key
                                """)
                                .setParameter("barcode", barcode)
                                .setParameter("name", name)
                                .setParameter("categoryId", categoryId)
                                .setParameter("type", productType)
                                .setParameter("unit", unit)
                                .setParameter("costPrice", costPrice)
                                .setParameter("sellingPrice", sellingPrice)
                                .setParameter("minStock", minStock)
                                .setParameter("description", description.isBlank() ? null : description)
                                .setParameter("key", code)
                                .executeUpdate();

                        if ("PACKED".equals(productType) && requestedStock.compareTo(currentStock) > 0) {
                            packedTargetProductId = productId;
                            packedQtyToConvert = requestedStock.subtract(currentStock);
                        } else {
                            session.createNativeQuery("""
                                    UPDATE products
                                    SET current_stock = :stock
                                    WHERE product_code = :key
                                    """)
                                    .setParameter("stock", requestedStock)
                                    .setParameter("key", code)
                                    .executeUpdate();
                        }

                        if ("PACKED".equals(productType)) {
                            Long sourceBulkId = requireBulkProductId(session, linkedBulkCode);
                            if (ratio.compareTo(BigDecimal.ZERO) <= 0) {
                                throw new IllegalArgumentException("Conversion ratio must be greater than zero.");
                            }
                            upsertConversionRuleForPacked(session, sourceBulkId, productId, ratio, userId);
                        } else {
                            deactivateConversionRulesForTarget(session, productId);
                        }
                    }
                    case STOCK -> {
                        String code = key == null ? "" : key.trim();
                        String name = values.get(1).trim();
                        String productType = values.get(2).trim().toUpperCase();
                        BigDecimal requestedStock = new BigDecimal(values.get(3));
                        BigDecimal price = new BigDecimal(values.get(4));

                        if (code.isBlank()) {
                            throw new IllegalArgumentException("Product code is required.");
                        }
                        if (name.isBlank()) {
                            throw new IllegalArgumentException("Product name is required.");
                        }
                        if (!"NORMAL".equals(productType) && !"BULK".equals(productType)
                                && !"PACKED".equals(productType)) {
                            throw new IllegalArgumentException("Product type must be one of: NORMAL, BULK, PACKED.");
                        }
                        if (requestedStock.compareTo(BigDecimal.ZERO) < 0) {
                            throw new IllegalArgumentException("Stock cannot be negative.");
                        }
                        if (price.compareTo(BigDecimal.ZERO) < 0) {
                            throw new IllegalArgumentException("Price cannot be negative.");
                        }

                        Object row = session.createNativeQuery("""
                                SELECT id, current_stock
                                FROM products
                                WHERE product_code = :code
                                LIMIT 1
                                """)
                                .setParameter("code", code)
                                .uniqueResult();

                        if (row == null) {
                            throw new IllegalArgumentException("Product code not found: " + code);
                        }

                        Object[] cols = (Object[]) row;
                        Long productId = ((Number) cols[0]).longValue();
                        BigDecimal currentStock = new BigDecimal(cols[1].toString());

                        session.createNativeQuery("""
                                UPDATE products
                                SET name = :name,
                                    product_type = :type,
                                    selling_price = :price
                                WHERE product_code = :key
                                """)
                                .setParameter("name", name)
                                .setParameter("type", productType)
                                .setParameter("price", price)
                                .setParameter("key", code)
                                .executeUpdate();

                        if ("PACKED".equals(productType)) {
                            if (requestedStock.compareTo(currentStock) > 0) {
                                packedTargetProductId = productId;
                                packedQtyToConvert = requestedStock.subtract(currentStock);
                            } else {
                                session.createNativeQuery("""
                                        UPDATE products
                                        SET current_stock = :stock
                                        WHERE product_code = :key
                                        """)
                                        .setParameter("stock", requestedStock)
                                        .setParameter("key", code)
                                        .executeUpdate();
                            }
                        } else {
                            session.createNativeQuery("""
                                    UPDATE products
                                    SET current_stock = :stock
                                    WHERE product_code = :key
                                    """)
                                    .setParameter("stock", requestedStock)
                                    .setParameter("key", code)
                                    .executeUpdate();
                        }
                    }
                    case PRODUCTION -> updateProduction(session, key, values, userId);
                    case CATEGORIES -> {
                        String oldName = key == null ? "" : key.trim();
                        String newName = values.get(0).trim();
                        String description = values.get(1).trim();
                        String status = values.size() > 2 ? values.get(2).trim() : "ACTIVE";

                        if (newName.isBlank()) {
                            throw new IllegalArgumentException("Category name is required.");
                        }

                        if (!oldName.equalsIgnoreCase(newName)) {
                            Number existingId = (Number) session.createNativeQuery(
                                    "SELECT id FROM categories WHERE name = :name LIMIT 1")
                                    .setParameter("name", newName)
                                    .uniqueResult();
                            if (existingId != null) {
                                throw new IllegalArgumentException("Category name already exists: " + newName);
                            }
                        }

                        session.createNativeQuery("""
                                UPDATE categories
                                SET name = :newName,
                                    description = :description,
                                    status = :status
                                WHERE name = :oldName
                                """)
                                .setParameter("newName", newName)
                                .setParameter("description", description.isBlank() ? null : description)
                                .setParameter("status", status)
                                .setParameter("oldName", oldName)
                                .executeUpdate();
                    }
                    case SUPPLIERS -> {
                        String supplierCode = key == null ? "" : key.trim();
                        String supplierName = values.get(1).trim();
                        String companyName = values.size() > 2 ? values.get(2).trim() : "";
                        String phone = values.size() > 3 ? values.get(3).trim() : "";
                        String email = values.size() > 4 ? values.get(4).trim() : "";
                        String address = values.size() > 5 ? values.get(5).trim() : "";
                        String notes = values.size() > 6 ? values.get(6).trim() : "";
                        String status = values.size() > 7 ? values.get(7).trim() : "ACTIVE";

                        validateSupplierPayload(supplierCode, supplierName, phone, email);

                        session.createNativeQuery("""
                                UPDATE suppliers
                                SET name = :name,
                                    phone = :phone,
                                    email = :email,
                                    status = :status
                                WHERE supplier_code = :key
                                """)
                                .setParameter("name", supplierName)
                                .setParameter("phone", phone.isBlank() ? null : phone)
                                .setParameter("email", email.isBlank() ? null : email)
                                .setParameter("status", status)
                                .setParameter("key", supplierCode)
                                .executeUpdate();
                    }
                    case CUSTOMERS -> {
                        String customerCode = key == null ? "" : key.trim();
                        String customerName = values.get(1).trim();
                        String phone = values.size() > 2 ? values.get(2).trim() : "";
                        String email = values.size() > 3 ? values.get(3).trim() : "";
                        String address = values.size() > 4 ? values.get(4).trim() : "";
                        String status = values.size() > 5 ? values.get(5).trim() : "ACTIVE";

                        validateCustomerPayload(customerCode, customerName, phone, email);

                        session.createNativeQuery("""
                                UPDATE customers
                                SET name = :name,
                                    phone = :phone,
                                    email = :email,
                                    address = :address,
                                    status = :status
                                WHERE customer_code = :key
                                """)
                                .setParameter("name", customerName)
                                .setParameter("phone", phone.isBlank() ? null : phone)
                                .setParameter("email", email.isBlank() ? null : email)
                                .setParameter("address", address.isBlank() ? null : address)
                                .setParameter("status", status)
                                .setParameter("key", customerCode)
                                .executeUpdate();
                    }
                    case CONVERSION_RULES -> {
                        Long sourceId = productIdByCode(session, values.get(0));
                        Long targetId = productIdByCode(session, values.get(1));
                        BigDecimal ratio = new BigDecimal(values.get(2));
                        String status = values.size() > 3 ? values.get(3).trim() : "ACTIVE";
                        String description = values.size() > 4 ? values.get(4).trim() : "";
                        Long ruleId = Long.parseLong(key);

                        validateConversionRulePayload(session, sourceId, targetId, ratio);

                        Number usageCount = (Number) session.createNativeQuery(
                                "SELECT COUNT(*) FROM stock_conversions WHERE rule_id = :id")
                                .setParameter("id", ruleId)
                                .uniqueResult();
                        if (usageCount != null && usageCount.longValue() > 0) {
                            Object existingRow = session.createNativeQuery("""
                                    SELECT source_product_id, target_product_id, ratio_decimal
                                    FROM conversion_rules
                                    WHERE id = :id
                                    LIMIT 1
                                    """)
                                    .setParameter("id", ruleId)
                                    .uniqueResult();
                            if (!(existingRow instanceof Object[] cols)) {
                                throw new IllegalStateException("Conversion rule not found.");
                            }

                            Long existingSource = ((Number) cols[0]).longValue();
                            Long existingTarget = ((Number) cols[1]).longValue();
                            BigDecimal existingRatio;
                            try {
                                existingRatio = new BigDecimal(Objects.toString(cols[2], "0"));
                            } catch (NumberFormatException ex) {
                                existingRatio = BigDecimal.ZERO;
                            }
                            boolean structureChanged = !existingSource.equals(sourceId)
                                    || !existingTarget.equals(targetId)
                                    || existingRatio.compareTo(ratio) != 0;
                            if (structureChanged) {
                                throw new IllegalStateException(
                                        "This conversion rule has historical transactions. You can only activate/deactivate it.");
                            }
                        }

                        Number duplicateTarget = (Number) session.createNativeQuery("""
                                SELECT COUNT(*)
                                FROM conversion_rules
                                WHERE target_product_id = :targetId
                                  AND id <> :id
                                  AND is_active = 1
                                """)
                                .setParameter("targetId", targetId)
                                .setParameter("id", ruleId)
                                .uniqueResult();
                        if ("ACTIVE".equalsIgnoreCase(status) && duplicateTarget != null
                                && duplicateTarget.longValue() > 0) {
                            throw new IllegalArgumentException(
                                    "One retail product can have only one ACTIVE conversion rule.");
                        }

                        session.createNativeQuery("""
                                UPDATE conversion_rules
                                SET source_product_id = :sourceId,
                                    target_product_id = :targetId,
                                    source_qty_per_batch = :sourceQty,
                                    ratio_decimal = :ratio,
                                    is_active = :active,
                                    description = :description
                                WHERE id = :id
                                """)
                                .setParameter("sourceId", sourceId)
                                .setParameter("targetId", targetId)
                                .setParameter("sourceQty", ratio)
                                .setParameter("ratio", ratio)
                                .setParameter("active", "ACTIVE".equalsIgnoreCase(status) ? 1 : 0)
                                .setParameter("description", description.isBlank() ? null : description)
                                .setParameter("id", ruleId)
                                .executeUpdate();
                    }
                    case USERS -> {
                        Long targetUserId = Long.parseLong(key);
                        String fullName = values.get(0).trim();
                        String username = values.get(1).trim();
                        String email = values.size() > 2 ? values.get(2).trim() : "";
                        String password = values.size() > 3 ? values.get(3).trim() : "";
                        String phone = values.size() > 4 ? values.get(4).trim() : "";
                        String roleName = values.size() > 5 ? values.get(5).trim().toUpperCase() : "CUSTOM";
                        String status = values.size() > 6 ? values.get(6).trim().toUpperCase() : "ACTIVE";
                        String allowedCsv = values.size() > 7 ? values.get(7).trim() : "";
                        String deniedCsv = values.size() > 8 ? values.get(8).trim() : "";

                        validateUserPayload(fullName, username, email, null, roleName);

                        Number duplicate = (Number) session.createNativeQuery(
                                "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(:username) AND id <> :id")
                                .setParameter("username", username)
                                .setParameter("id", targetUserId)
                                .uniqueResult();
                        if (duplicate != null && duplicate.longValue() > 0) {
                            throw new IllegalArgumentException("Username already exists: " + username);
                        }

                        Long roleId = roleIdByName(session, roleName);

                        String sql = password.isBlank()
                                ? """
                                        UPDATE users
                                        SET username = :username,
                                            full_name = :fullName,
                                            email = :email,
                                            phone = :phone,
                                            role_id = :roleId,
                                            is_active = :isActive
                                        WHERE id = :id
                                        """
                                : """
                                        UPDATE users
                                        SET username = :username,
                                            full_name = :fullName,
                                            email = :email,
                                            phone = :phone,
                                            role_id = :roleId,
                                            is_active = :isActive,
                                            password_hash = :passwordHash
                                        WHERE id = :id
                                        """;

                        var query = session.createNativeQuery(sql)
                                .setParameter("username", username)
                                .setParameter("fullName", fullName)
                                .setParameter("email", email.isBlank() ? null : email)
                                .setParameter("phone", phone.isBlank() ? null : phone)
                                .setParameter("roleId", roleId)
                                .setParameter("isActive", "ACTIVE".equals(status) ? 1 : 0)
                                .setParameter("id", targetUserId);
                        if (!password.isBlank()) {
                            query.setParameter("passwordHash", BCrypt.hashpw(password, BCrypt.gensalt()));
                        }
                        query.executeUpdate();

                        syncUserPermissionOverrides(session, targetUserId, allowedCsv, deniedCsv);
                    }
                    default -> throw new IllegalArgumentException("Unsupported update module: " + moduleId);
                }
                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }

        if (packedTargetProductId != null && packedQtyToConvert.compareTo(BigDecimal.ZERO) > 0) {
            inventoryService.createPackingConversion(
                    packedTargetProductId,
                    packedQtyToConvert,
                    userId,
                    "Manual packed stock edit increase");
        }
    }

    @Override
    public void deleteRecord(ModuleId moduleId, String key, Long userId) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                requirePermissionFor(session, userId, moduleId, "delete");
                switch (moduleId) {
                    case PRODUCTS, STOCK -> session.createNativeQuery("""
                            UPDATE products
                            SET status = 'INACTIVE'
                            WHERE product_code = :key
                            """)
                            .setParameter("key", key)
                            .executeUpdate();
                    case CATEGORIES -> session.createNativeQuery("""
                            UPDATE categories
                            SET status = 'INACTIVE'
                            WHERE name = :key
                            """)
                            .setParameter("key", key)
                            .executeUpdate();
                    case SUPPLIERS -> {
                        Number purchaseCount = (Number) session.createNativeQuery(
                                "SELECT COUNT(*) FROM purchases WHERE supplier_id = (SELECT id FROM suppliers WHERE supplier_code = :key)")
                                .setParameter("key", key)
                                .uniqueResult();

                        if (purchaseCount != null && purchaseCount.longValue() > 0) {
                            throw new IllegalStateException(
                                    "Cannot deactivate supplier with existing purchase history. Total purchases: "
                                            + purchaseCount.longValue());
                        }

                        session.createNativeQuery("""
                                UPDATE suppliers
                                SET status = 'INACTIVE'
                                WHERE supplier_code = :key
                                """)
                                .setParameter("key", key)
                                .executeUpdate();
                    }
                    case CUSTOMERS -> {
                        Number salesCount = (Number) session.createNativeQuery(
                                "SELECT COUNT(*) FROM sales WHERE customer_id = (SELECT id FROM customers WHERE customer_code = :key)")
                                .setParameter("key", key)
                                .uniqueResult();

                        if (salesCount != null && salesCount.longValue() > 0) {
                            throw new IllegalStateException(
                                    "Cannot deactivate customer with existing sales history. Total sales: "
                                            + salesCount.longValue());
                        }

                        session.createNativeQuery("""
                                UPDATE customers
                                SET status = 'INACTIVE'
                                WHERE customer_code = :key
                                """)
                                .setParameter("key", key)
                                .executeUpdate();
                    }
                    case CONVERSION_RULES -> {
                        Long ruleId = Long.parseLong(key);
                        Number usageCount = (Number) session.createNativeQuery(
                                "SELECT COUNT(*) FROM stock_conversions WHERE rule_id = :id")
                                .setParameter("id", ruleId)
                                .uniqueResult();
                        if (usageCount != null && usageCount.longValue() > 0) {
                            throw new IllegalStateException(
                                    "Cannot delete conversion rule with transaction history. Use deactivate instead.");
                        }

                        session.createNativeQuery("DELETE FROM conversion_rules WHERE id = :id")
                                .setParameter("id", ruleId)
                                .executeUpdate();
                    }
                    case USERS -> {
                        Long targetUserId = Long.parseLong(key);
                        if (Objects.equals(targetUserId, userId)) {
                            throw new IllegalStateException("You cannot delete your own account.");
                        }

                        long referenceCount = userReferenceCount(session, targetUserId);
                        if (referenceCount > 0) {
                            throw new IllegalStateException(
                                    "Cannot delete user with transaction history. Use Deactivate/Activate instead.");
                        }

                        session.createNativeQuery("DELETE FROM user_permissions WHERE user_id = :id")
                                .setParameter("id", targetUserId)
                                .executeUpdate();

                        Number affected = (Number) session.createNativeQuery("""
                                DELETE FROM users
                                WHERE id = :id
                                """)
                                .setParameter("id", targetUserId)
                                .executeUpdate();

                        if (affected == null || affected.intValue() == 0) {
                            throw new IllegalArgumentException("User not found.");
                        }
                    }
                    case PRODUCTION -> deleteProduction(session, key, userId);
                    default -> throw new IllegalArgumentException("Unsupported delete module: " + moduleId);
                }
                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }
    }

    @Override
    public void recordPurchase(String supplierCode, String productCode, BigDecimal quantity, BigDecimal unitCost,
            Long userId) {
        Long supplierId;
        Long productId;
        Long purchaseId;

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                supplierId = supplierIdByCode(session, supplierCode);
                productId = productIdByCode(session, productCode);
                String purchaseNo = "PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                BigDecimal total = quantity.multiply(unitCost);

                session.createNativeQuery("""
                        INSERT INTO purchases
                        (purchase_no, supplier_id, purchase_date, subtotal, grand_total, created_by)
                        VALUES (:purchaseNo, :supplierId, :purchaseDate, :subtotal, :grandTotal, :createdBy)
                        """)
                        .setParameter("purchaseNo", purchaseNo)
                        .setParameter("supplierId", supplierId)
                        .setParameter("purchaseDate", LocalDateTime.now())
                        .setParameter("subtotal", total)
                        .setParameter("grandTotal", total)
                        .setParameter("createdBy", userId)
                        .executeUpdate();

                Number purchaseIdNum = (Number) session
                        .createNativeQuery("SELECT id FROM purchases WHERE purchase_no = :purchaseNo")
                        .setParameter("purchaseNo", purchaseNo)
                        .uniqueResult();
                purchaseId = purchaseIdNum.longValue();

                session.createNativeQuery("""
                        INSERT INTO purchase_items
                        (purchase_id, product_id, qty, unit_cost, line_total)
                        VALUES (:purchaseId, :productId, :qty, :unitCost, :lineTotal)
                        """)
                        .setParameter("purchaseId", purchaseId)
                        .setParameter("productId", productId)
                        .setParameter("qty", quantity)
                        .setParameter("unitCost", unitCost)
                        .setParameter("lineTotal", total)
                        .executeUpdate();

                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }

        inventoryService
                .recordPurchase(new PurchaseStockCommand(productId, quantity, purchaseId, userId, "Purchase entry"));
    }

    @Override
    public void recordSale(String productCode, BigDecimal quantity, Long userId) {
        Long productId;
        Long saleId;

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                productId = productIdByCode(session, productCode);
                BigDecimal unitPrice = (BigDecimal) session
                        .createNativeQuery("SELECT selling_price FROM products WHERE id = :id")
                        .setParameter("id", productId)
                        .uniqueResult();
                BigDecimal total = unitPrice.multiply(quantity);
                String invoiceNo = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                session.createNativeQuery("""
                        INSERT INTO sales
                        (invoice_no, sale_date, subtotal, grand_total, payment_status, created_by)
                        VALUES (:invoiceNo, :saleDate, :subtotal, :grandTotal, 'PAID', :createdBy)
                        """)
                        .setParameter("invoiceNo", invoiceNo)
                        .setParameter("saleDate", LocalDateTime.now())
                        .setParameter("subtotal", total)
                        .setParameter("grandTotal", total)
                        .setParameter("createdBy", userId)
                        .executeUpdate();

                Number saleIdNum = (Number) session
                        .createNativeQuery("SELECT id FROM sales WHERE invoice_no = :invoiceNo")
                        .setParameter("invoiceNo", invoiceNo)
                        .uniqueResult();
                saleId = saleIdNum.longValue();

                session.createNativeQuery("""
                        INSERT INTO sale_items (sale_id, product_id, qty, unit_price, line_total)
                        VALUES (:saleId, :productId, :qty, :unitPrice, :lineTotal)
                        """)
                        .setParameter("saleId", saleId)
                        .setParameter("productId", productId)
                        .setParameter("qty", quantity)
                        .setParameter("unitPrice", unitPrice)
                        .setParameter("lineTotal", total)
                        .executeUpdate();
                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }

        inventoryService.recordSale(new SaleStockCommand(productId, quantity, saleId, userId, "POS checkout"));
    }

    @Override
    public void createConversion(String targetProductCode, BigDecimal targetQuantity, Long userId) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Long targetId = productIdByCode(session, targetProductCode);

            inventoryService.createPackingConversion(targetId, targetQuantity, userId, "Packing conversion");
        }
    }

    @Override
    public void reverseConversion(String conversionNo, String reason, Long userId) {
        if (conversionNo == null || conversionNo.isBlank()) {
            throw new IllegalArgumentException("Conversion number is required.");
        }

        Long conversionId;
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Object row = session.createNativeQuery("""
                    SELECT id, is_voided
                    FROM stock_conversions
                    WHERE conversion_no = :conversionNo
                    LIMIT 1
                    """)
                    .setParameter("conversionNo", conversionNo.trim())
                    .uniqueResult();

            if (row == null) {
                throw new IllegalArgumentException("Conversion not found: " + conversionNo);
            }

            Object[] cols = (Object[]) row;
            conversionId = ((Number) cols[0]).longValue();
            boolean voided = ((Number) cols[1]).intValue() == 1;
            if (voided) {
                throw new IllegalStateException("Conversion is already reversed.");
            }
        }

        String reverseReason = reason == null || reason.isBlank() ? "Conversion reversed" : reason.trim();
        try {
            inventoryService.voidConversion(new VoidConversionCommand(conversionId, userId, reverseReason));
        } catch (RuntimeException ex) {
            String message = ex.getMessage();
            if (message != null && message.toLowerCase().contains("insufficient stock")) {
                throw new IllegalStateException("Cannot reverse conversion because packets were already sold.");
            }
            throw ex;
        }
    }

    @Override
    public void adjustStock(String productCode, BigDecimal quantity, boolean increase, String reason, Long userId) {
        if (productCode == null || productCode.isBlank()) {
            throw new IllegalArgumentException("Product code is required.");
        }

        Long productId;
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            productId = productIdByCode(session, productCode.trim());
        }

        inventoryService.adjustStock(new AdjustmentStockCommand(productId, quantity, increase, reason, userId));
    }

    @Override
    public void refundSale(String invoiceNo, Long userId) {
        if (invoiceNo == null || invoiceNo.isBlank()) {
            throw new IllegalArgumentException("Invoice number is required for refund.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            HibernateSessionContext.bind(session);
            try {
                Object saleRow = session.createNativeQuery("""
                        SELECT id, payment_status
                        FROM sales
                        WHERE invoice_no = :invoiceNo
                        LIMIT 1
                        """)
                        .setParameter("invoiceNo", invoiceNo.trim())
                        .uniqueResult();

                if (saleRow == null) {
                    throw new IllegalArgumentException("Sale not found for invoice: " + invoiceNo);
                }

                Object[] sale = (Object[]) saleRow;
                Long saleId = ((Number) sale[0]).longValue();
                String paymentStatus = String.valueOf(sale[1]);

                if ("REFUNDED".equalsIgnoreCase(paymentStatus)) {
                    throw new IllegalStateException("Sale already refunded.");
                }

                List<?> rows = session.createNativeQuery("""
                        SELECT product_id, qty
                        FROM sale_items
                        WHERE sale_id = :saleId
                        """)
                        .setParameter("saleId", saleId)
                        .list();

                for (Object row : rows) {
                    Object[] cols = (Object[]) row;
                    Long productId = ((Number) cols[0]).longValue();
                    BigDecimal qty = new BigDecimal(cols[1].toString());
                    inventoryService.recordPurchaseWithinTransaction(
                            new PurchaseStockCommand(productId, qty, saleId, userId, "Sale refund: " + invoiceNo));
                }

                session.createNativeQuery("""
                        UPDATE sales
                        SET payment_status = 'REFUNDED'
                        WHERE id = :saleId
                        """)
                        .setParameter("saleId", saleId)
                        .executeUpdate();

                session.createNativeQuery("""
                        INSERT INTO user_activity_logs
                        (user_id, activity_type, module, ref_type, ref_id, details_json)
                        VALUES (:userId, 'REFUND', 'SALES', 'SALE', :saleId, JSON_OBJECT('invoice_no', :invoiceNo))
                        """)
                        .setParameter("userId", userId)
                        .setParameter("saleId", saleId)
                        .setParameter("invoiceNo", invoiceNo.trim())
                        .executeUpdate();

                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            } finally {
                HibernateSessionContext.clear();
            }
        }
    }

    @Override
    public CheckoutResult checkout(BillingCart cart, String paymentMethod, Long customerId, Long userId,
            BigDecimal discountTotal) {
        if (cart == null || cart.items().isEmpty()) {
            throw new IllegalArgumentException("Cart is empty");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            HibernateSessionContext.bind(session);
            try {
                String roleName = (String) session.createNativeQuery("""
                        SELECT r.name
                        FROM users u
                        JOIN roles r ON r.id = u.role_id
                        WHERE u.id = :userId
                        """)
                        .setParameter("userId", userId)
                        .uniqueResult();
                if ("CASHIER".equalsIgnoreCase(roleName)) {
                    Number approvedOpen = (Number) session.createNativeQuery("""
                            SELECT COUNT(*)
                            FROM cash_register
                            WHERE user_id = :userId
                              AND DATE(open_time) = CURDATE()
                              AND status = 'approved_open'
                            """)
                            .setParameter("userId", userId)
                            .uniqueResult();
                    if (approvedOpen == null || approvedOpen.longValue() == 0L) {
                        throw new IllegalStateException(
                                "Opening cash is not approved. Please complete petty cash approval before making sales.");
                    }
                }

                BigDecimal subtotal = cart.subtotal();
                BigDecimal discount = discountTotal == null ? BigDecimal.ZERO : discountTotal;
                if (discount.compareTo(BigDecimal.ZERO) < 0) {
                    discount = BigDecimal.ZERO;
                }
                if (discount.compareTo(subtotal) > 0) {
                    discount = subtotal;
                }

                BigDecimal taxRate = taxRate(session);
                BigDecimal taxable = subtotal.subtract(discount);
                if (taxable.compareTo(BigDecimal.ZERO) < 0) {
                    taxable = BigDecimal.ZERO;
                }
                BigDecimal taxTotal = taxable.multiply(taxRate).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                BigDecimal grandTotal = taxable.add(taxTotal).setScale(2, RoundingMode.HALF_UP);

                String invoiceNo = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                session.createNativeQuery(
                        """
                                INSERT INTO sales
                                (invoice_no, customer_id, sale_date, subtotal, discount_total, tax_total, grand_total, payment_status, created_by)
                                VALUES (:invoiceNo, :customerId, :saleDate, :subtotal, :discount, :tax, :grandTotal, :paymentStatus, :createdBy)
                                """)
                        .setParameter("invoiceNo", invoiceNo)
                        .setParameter("customerId", customerId)
                        .setParameter("saleDate", LocalDateTime.now())
                        .setParameter("subtotal", subtotal)
                        .setParameter("discount", discount)
                        .setParameter("tax", taxTotal)
                        .setParameter("grandTotal", grandTotal)
                        .setParameter("paymentStatus", paymentMethod == null ? "PAID" : paymentMethod.toUpperCase())
                        .setParameter("createdBy", userId)
                        .executeUpdate();

                Number saleIdNumber = (Number) session
                        .createNativeQuery("SELECT id FROM sales WHERE invoice_no = :invoiceNo")
                        .setParameter("invoiceNo", invoiceNo)
                        .uniqueResult();
                if (saleIdNumber == null) {
                    throw new IllegalStateException("Failed to resolve sale id for invoice: " + invoiceNo);
                }
                Long saleId = saleIdNumber.longValue();

                BigDecimal discountRemaining = discount;
                List<BillingCart.BillingCartItem> items = cart.items();
                BigDecimal totalLineSubtotal = BigDecimal.ZERO;
                for (BillingCart.BillingCartItem item : items) {
                    totalLineSubtotal = totalLineSubtotal.add(item.lineTotal());
                }

                for (int index = 0; index < items.size(); index++) {
                    BillingCart.BillingCartItem item = items.get(index);
                    BigDecimal lineSubtotal = item.lineTotal();
                    BigDecimal lineDiscount = BigDecimal.ZERO;
                    if (discount.compareTo(BigDecimal.ZERO) > 0 && totalLineSubtotal.compareTo(BigDecimal.ZERO) > 0) {
                        if (index == items.size() - 1) {
                            lineDiscount = discountRemaining;
                        } else {
                            lineDiscount = discount.multiply(lineSubtotal)
                                    .divide(totalLineSubtotal, 2, RoundingMode.HALF_UP);
                            if (lineDiscount.compareTo(discountRemaining) > 0) {
                                lineDiscount = discountRemaining;
                            }
                            discountRemaining = discountRemaining.subtract(lineDiscount);
                        }
                    }

                    inventoryService.recordSaleWithinTransaction(new SaleStockCommand(
                            item.productId(),
                            item.quantity(),
                            saleId,
                            userId,
                            "POS checkout"));

                    session.createNativeQuery("""
                            INSERT INTO sale_items
                            (sale_id, product_id, qty, unit_price, discount_amount, line_total)
                            VALUES (:saleId, :productId, :qty, :unitPrice, :discountAmount, :lineTotal)
                            """)
                            .setParameter("saleId", saleId)
                            .setParameter("productId", item.productId())
                            .setParameter("qty", item.quantity())
                            .setParameter("unitPrice", item.unitPrice())
                            .setParameter("discountAmount", lineDiscount)
                            .setParameter("lineTotal",
                                    lineSubtotal.subtract(lineDiscount).setScale(2, RoundingMode.HALF_UP))
                            .executeUpdate();
                }

                session.createNativeQuery("""
                        INSERT INTO sale_payments
                        (sale_id, payment_method, amount, reference_no, paid_at)
                        VALUES (:saleId, :paymentMethod, :amount, :referenceNo, :paidAt)
                        """)
                        .setParameter("saleId", saleId)
                        .setParameter("paymentMethod", paymentMethod == null ? "CASH" : paymentMethod.toUpperCase())
                        .setParameter("amount", grandTotal)
                        .setParameter("referenceNo", "")
                        .setParameter("paidAt", LocalDateTime.now())
                        .executeUpdate();

                tx.commit();
                return new CheckoutResult(saleId, invoiceNo, subtotal.setScale(2, RoundingMode.HALF_UP), discount,
                        taxTotal, grandTotal);
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            } finally {
                HibernateSessionContext.clear();
            }
        }
    }

    @Override
    public void createPurchase(String supplierCode, List<PurchaseItemInput> items, String paymentMethod,
            BigDecimal paidAmount, LocalDateTime purchaseDate, Long userId) {
        if (supplierCode == null || supplierCode.isBlank()) {
            throw new IllegalArgumentException("Supplier is required.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("At least one product is required.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            HibernateSessionContext.bind(session);
            try {
                Long supplierId = supplierIdByCode(session, supplierCode.trim());
                String purchaseNo = "PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                LocalDateTime effectiveDate = purchaseDate == null ? LocalDateTime.now() : purchaseDate;

                BigDecimal subtotal = BigDecimal.ZERO;
                for (PurchaseItemInput item : items) {
                    validatePurchaseItem(item);
                    subtotal = subtotal.add(item.quantity().multiply(item.unitCost()));
                }
                subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
                BigDecimal paid = paidAmount == null ? BigDecimal.ZERO
                        : paidAmount.max(BigDecimal.ZERO)
                                .setScale(2, RoundingMode.HALF_UP);
                if (paid.compareTo(subtotal) > 0) {
                    paid = subtotal;
                }
                BigDecimal due = subtotal.subtract(paid).setScale(2, RoundingMode.HALF_UP);
                String status = due.compareTo(BigDecimal.ZERO) == 0 ? "PAID"
                        : paid.compareTo(BigDecimal.ZERO) > 0 ? "PARTIAL" : "UNPAID";
                String method = paymentMethod == null || paymentMethod.isBlank() ? "CASH"
                        : paymentMethod.trim().toUpperCase();

                session.createNativeQuery("""
                        INSERT INTO purchases
                        (purchase_no, supplier_id, purchase_date, subtotal, discount_total, tax_total, grand_total,
                         payment_method, paid_amount, due_amount, payment_status, created_by)
                        VALUES (:purchaseNo, :supplierId, :purchaseDate, :subtotal, 0, 0, :grandTotal,
                                :paymentMethod, :paidAmount, :dueAmount, :paymentStatus, :createdBy)
                        """)
                        .setParameter("purchaseNo", purchaseNo)
                        .setParameter("supplierId", supplierId)
                        .setParameter("purchaseDate", effectiveDate)
                        .setParameter("subtotal", subtotal)
                        .setParameter("grandTotal", subtotal)
                        .setParameter("paymentMethod", method)
                        .setParameter("paidAmount", paid)
                        .setParameter("dueAmount", due)
                        .setParameter("paymentStatus", status)
                        .setParameter("createdBy", userId)
                        .executeUpdate();

                Number purchaseIdNum = (Number) session
                        .createNativeQuery("SELECT id FROM purchases WHERE purchase_no = :purchaseNo")
                        .setParameter("purchaseNo", purchaseNo)
                        .uniqueResult();
                if (purchaseIdNum == null) {
                    throw new IllegalStateException("Failed to resolve purchase id after save.");
                }
                Long purchaseId = purchaseIdNum.longValue();

                for (PurchaseItemInput item : items) {
                    Long productId = productIdByCode(session, item.productCode().trim());
                    BigDecimal lineTotal = item.quantity().multiply(item.unitCost()).setScale(2, RoundingMode.HALF_UP);

                    session.createNativeQuery("""
                            INSERT INTO purchase_items
                            (purchase_id, product_id, qty, unit_cost, line_total)
                            VALUES (:purchaseId, :productId, :qty, :unitCost, :lineTotal)
                            """)
                            .setParameter("purchaseId", purchaseId)
                            .setParameter("productId", productId)
                            .setParameter("qty", item.quantity())
                            .setParameter("unitCost", item.unitCost())
                            .setParameter("lineTotal", lineTotal)
                            .executeUpdate();

                    inventoryService.recordPurchaseWithinTransaction(
                            new PurchaseStockCommand(productId, item.quantity(), purchaseId, userId,
                                    "Purchase create"));
                }

                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            } finally {
                HibernateSessionContext.clear();
            }
        }
    }

    @Override
    public void updatePurchase(String purchaseNo, String supplierCode, List<PurchaseItemInput> items,
            String paymentMethod,
            BigDecimal paidAmount, LocalDateTime purchaseDate, Long userId) {
        if (purchaseNo == null || purchaseNo.isBlank()) {
            throw new IllegalArgumentException("Purchase ID is required.");
        }
        if (supplierCode == null || supplierCode.isBlank()) {
            throw new IllegalArgumentException("Supplier is required.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("At least one product is required.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            HibernateSessionContext.bind(session);
            try {
                Object header = session.createNativeQuery("""
                        SELECT id, COALESCE(payment_status, 'UNPAID')
                        FROM purchases
                        WHERE purchase_no = :purchaseNo
                        LIMIT 1
                        """)
                        .setParameter("purchaseNo", purchaseNo.trim())
                        .uniqueResult();
                if (header == null) {
                    throw new IllegalArgumentException("Purchase not found: " + purchaseNo);
                }
                Object[] headerCols = (Object[]) header;
                Long purchaseId = ((Number) headerCols[0]).longValue();
                String currentStatus = Objects.toString(headerCols[1], "UNPAID").toUpperCase();
                if ("PAID".equals(currentStatus) || "CANCELLED".equals(currentStatus)) {
                    throw new IllegalStateException("Only UNPAID or PARTIAL purchases can be edited.");
                }

                List<?> oldRows = session.createNativeQuery("""
                        SELECT product_id, qty
                        FROM purchase_items
                        WHERE purchase_id = :purchaseId
                        """)
                        .setParameter("purchaseId", purchaseId)
                        .list();

                for (Object oldRow : oldRows) {
                    Object[] cols = (Object[]) oldRow;
                    Long productId = ((Number) cols[0]).longValue();
                    BigDecimal qty = new BigDecimal(cols[1].toString());
                    inventoryService.recordSaleWithinTransaction(
                            new SaleStockCommand(productId, qty, purchaseId, userId, "Purchase edit reverse"));
                }

                session.createNativeQuery("DELETE FROM purchase_items WHERE purchase_id = :purchaseId")
                        .setParameter("purchaseId", purchaseId)
                        .executeUpdate();

                Long supplierId = supplierIdByCode(session, supplierCode.trim());
                LocalDateTime effectiveDate = purchaseDate == null ? LocalDateTime.now() : purchaseDate;

                BigDecimal subtotal = BigDecimal.ZERO;
                for (PurchaseItemInput item : items) {
                    validatePurchaseItem(item);
                    subtotal = subtotal.add(item.quantity().multiply(item.unitCost()));
                }
                subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
                BigDecimal paid = paidAmount == null ? BigDecimal.ZERO
                        : paidAmount.max(BigDecimal.ZERO)
                                .setScale(2, RoundingMode.HALF_UP);
                if (paid.compareTo(subtotal) > 0) {
                    paid = subtotal;
                }
                BigDecimal due = subtotal.subtract(paid).setScale(2, RoundingMode.HALF_UP);
                String status = due.compareTo(BigDecimal.ZERO) == 0 ? "PAID"
                        : paid.compareTo(BigDecimal.ZERO) > 0 ? "PARTIAL" : "UNPAID";
                String method = paymentMethod == null || paymentMethod.isBlank() ? "CASH"
                        : paymentMethod.trim().toUpperCase();

                session.createNativeQuery("""
                        UPDATE purchases
                        SET supplier_id = :supplierId,
                            purchase_date = :purchaseDate,
                            subtotal = :subtotal,
                            grand_total = :grandTotal,
                            payment_method = :paymentMethod,
                            paid_amount = :paidAmount,
                            due_amount = :dueAmount,
                            payment_status = :paymentStatus
                        WHERE id = :purchaseId
                        """)
                        .setParameter("supplierId", supplierId)
                        .setParameter("purchaseDate", effectiveDate)
                        .setParameter("subtotal", subtotal)
                        .setParameter("grandTotal", subtotal)
                        .setParameter("paymentMethod", method)
                        .setParameter("paidAmount", paid)
                        .setParameter("dueAmount", due)
                        .setParameter("paymentStatus", status)
                        .setParameter("purchaseId", purchaseId)
                        .executeUpdate();

                for (PurchaseItemInput item : items) {
                    Long productId = productIdByCode(session, item.productCode().trim());
                    BigDecimal lineTotal = item.quantity().multiply(item.unitCost()).setScale(2, RoundingMode.HALF_UP);

                    session.createNativeQuery("""
                            INSERT INTO purchase_items
                            (purchase_id, product_id, qty, unit_cost, line_total)
                            VALUES (:purchaseId, :productId, :qty, :unitCost, :lineTotal)
                            """)
                            .setParameter("purchaseId", purchaseId)
                            .setParameter("productId", productId)
                            .setParameter("qty", item.quantity())
                            .setParameter("unitCost", item.unitCost())
                            .setParameter("lineTotal", lineTotal)
                            .executeUpdate();

                    inventoryService.recordPurchaseWithinTransaction(
                            new PurchaseStockCommand(productId, item.quantity(), purchaseId, userId,
                                    "Purchase edit apply"));
                }

                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            } finally {
                HibernateSessionContext.clear();
            }
        }
    }

    @Override
    public void cancelPurchase(String purchaseNo, Long userId) {
        if (purchaseNo == null || purchaseNo.isBlank()) {
            throw new IllegalArgumentException("Purchase ID is required.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            HibernateSessionContext.bind(session);
            try {
                Object header = session.createNativeQuery("""
                        SELECT id, COALESCE(payment_status, 'UNPAID')
                        FROM purchases
                        WHERE purchase_no = :purchaseNo
                        LIMIT 1
                        """)
                        .setParameter("purchaseNo", purchaseNo.trim())
                        .uniqueResult();
                if (header == null) {
                    throw new IllegalArgumentException("Purchase not found: " + purchaseNo);
                }
                Object[] headerCols = (Object[]) header;
                Long purchaseId = ((Number) headerCols[0]).longValue();
                String status = Objects.toString(headerCols[1], "UNPAID").toUpperCase();
                if ("CANCELLED".equals(status)) {
                    throw new IllegalStateException("Purchase is already cancelled.");
                }

                List<?> rows = session.createNativeQuery("""
                        SELECT product_id, qty
                        FROM purchase_items
                        WHERE purchase_id = :purchaseId
                        """)
                        .setParameter("purchaseId", purchaseId)
                        .list();

                for (Object row : rows) {
                    Object[] cols = (Object[]) row;
                    Long productId = ((Number) cols[0]).longValue();
                    BigDecimal qty = new BigDecimal(cols[1].toString());
                    inventoryService.recordSaleWithinTransaction(
                            new SaleStockCommand(productId, qty, purchaseId, userId, "Purchase cancel reverse"));
                }

                session.createNativeQuery("""
                        UPDATE purchases
                        SET payment_status = 'CANCELLED',
                            paid_amount = 0,
                            due_amount = 0
                        WHERE id = :purchaseId
                        """)
                        .setParameter("purchaseId", purchaseId)
                        .executeUpdate();

                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            } finally {
                HibernateSessionContext.clear();
            }
        }
    }

    @Override
    public void saveSettings(Map<String, String> settings, Long userId) {
        if (settings == null || settings.isEmpty()) {
            return;
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                requirePermissionFor(session, userId, ModuleId.SETTINGS, "edit");
                for (Map.Entry<String, String> entry : settings.entrySet()) {
                    String key = entry.getKey() == null ? "" : entry.getKey().trim();
                    if (key.isBlank()) {
                        continue;
                    }
                    String value = entry.getValue() == null ? "" : entry.getValue().trim();
                    session.createNativeQuery("""
                            INSERT INTO settings (`key`, value_text, updated_by)
                            VALUES (:key, :value, :userId)
                            ON DUPLICATE KEY UPDATE
                                value_text = VALUES(value_text),
                                updated_by = VALUES(updated_by)
                            """)
                            .setParameter("key", key)
                            .setParameter("value", value)
                            .setParameter("userId", userId)
                            .executeUpdate();
                }
                tx.commit();
            } catch (RuntimeException ex) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw ex;
            }
        }
    }

    @Override
    public Long createSalesReturn(String invoiceNo, String reasonCode, String reasonDetails, String resolution,
            BigDecimal requestedAmount, Long userId) {
        if (invoiceNo == null || invoiceNo.isBlank()) {
            throw new IllegalArgumentException("Invoice number is required.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                requirePermissionFor(session, userId, ModuleId.RETURNS, "add");

                Object saleRow = session.createNativeQuery("""
                        SELECT id, grand_total, payment_status
                        FROM sales
                        WHERE invoice_no = :invoiceNo
                        LIMIT 1
                        """)
                        .setParameter("invoiceNo", invoiceNo.trim())
                        .uniqueResult();
                if (saleRow == null) {
                    throw new IllegalArgumentException("Invoice not found: " + invoiceNo);
                }
                Object[] saleCols = (Object[]) saleRow;
                Long saleId = ((Number) saleCols[0]).longValue();
                BigDecimal saleTotal = new BigDecimal(saleCols[1].toString());
                String paymentStatus = Objects.toString(saleCols[2], "PAID").toUpperCase();
                if ("REFUNDED".equals(paymentStatus)) {
                    throw new IllegalStateException("This invoice is already refunded.");
                }

                BigDecimal amount = requestedAmount == null ? saleTotal
                        : requestedAmount.setScale(2, RoundingMode.HALF_UP);
                if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("Return amount must be greater than zero.");
                }
                if (amount.compareTo(saleTotal) > 0) {
                    amount = saleTotal;
                }

                String mode = resolution == null ? "REFUND" : resolution.trim().toUpperCase();
                if (!"REFUND".equals(mode) && !"CREDIT_NOTE".equals(mode)) {
                    mode = "REFUND";
                }
                BigDecimal refundAmount = "REFUND".equals(mode) ? amount : BigDecimal.ZERO;
                BigDecimal creditAmount = "CREDIT_NOTE".equals(mode) ? amount : BigDecimal.ZERO;
                String returnNo = "SRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                session.createNativeQuery("""
                        INSERT INTO sales_returns
                        (return_number, original_sale_id, return_date, return_type, total_return_amount,
                         refund_method, refund_amount, credit_amount, reason_category, reason_details,
                         approval_status, created_by)
                        VALUES (:returnNo, :saleId, :returnDate, :returnType, :amount,
                                :refundMethod, :refundAmount, :creditAmount, :reasonCategory, :reasonDetails,
                                'PENDING', :createdBy)
                        """)
                        .setParameter("returnNo", returnNo)
                        .setParameter("saleId", saleId)
                        .setParameter("returnDate", LocalDateTime.now())
                        .setParameter("returnType", mode)
                        .setParameter("amount", amount)
                        .setParameter("refundMethod", "REFUND".equals(mode) ? "CASH" : "CREDIT_NOTE")
                        .setParameter("refundAmount", refundAmount)
                        .setParameter("creditAmount", creditAmount)
                        .setParameter("reasonCategory",
                                reasonCode == null || reasonCode.isBlank() ? null : reasonCode.trim())
                        .setParameter("reasonDetails",
                                reasonDetails == null || reasonDetails.isBlank() ? null : reasonDetails.trim())
                        .setParameter("createdBy", userId)
                        .executeUpdate();

                Number returnId = (Number) session.createNativeQuery(
                        "SELECT id FROM sales_returns WHERE return_number = :returnNo")
                        .setParameter("returnNo", returnNo)
                        .uniqueResult();

                session.createNativeQuery("""
                        INSERT INTO user_activity_logs
                        (user_id, activity_type, module, ref_type, ref_id, details_json)
                        VALUES (:userId, 'RETURN_CREATE', 'RETURNS', 'SALES_RETURN', :refId,
                                JSON_OBJECT('return_number', :returnNo, 'invoice_no', :invoiceNo))
                        """)
                        .setParameter("userId", userId)
                        .setParameter("refId", returnId == null ? 0L : returnId.longValue())
                        .setParameter("returnNo", returnNo)
                        .setParameter("invoiceNo", invoiceNo.trim())
                        .executeUpdate();

                tx.commit();
                return returnId == null ? 0L : returnId.longValue();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }
    }

    @Override
    public Long createPurchaseReturn(String purchaseNo, String reasonCode, String reasonDetails,
            BigDecimal requestedAmount, Long userId) {
        if (purchaseNo == null || purchaseNo.isBlank()) {
            throw new IllegalArgumentException("Purchase number is required.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                requirePermissionFor(session, userId, ModuleId.RETURNS, "add");

                Object row = session.createNativeQuery("""
                        SELECT id, supplier_id, grand_total
                        FROM purchases
                        WHERE purchase_no = :purchaseNo
                        LIMIT 1
                        """)
                        .setParameter("purchaseNo", purchaseNo.trim())
                        .uniqueResult();
                if (row == null) {
                    throw new IllegalArgumentException("Purchase not found: " + purchaseNo);
                }
                Object[] cols = (Object[]) row;
                Long purchaseId = ((Number) cols[0]).longValue();
                Long supplierId = ((Number) cols[1]).longValue();
                BigDecimal purchaseTotal = new BigDecimal(cols[2].toString());

                BigDecimal amount = requestedAmount == null ? purchaseTotal
                        : requestedAmount.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("Return amount must be greater than zero.");
                }
                if (amount.compareTo(purchaseTotal) > 0) {
                    amount = purchaseTotal;
                }

                String returnNo = "PRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                session.createNativeQuery("""
                        INSERT INTO purchase_returns
                        (return_number, original_purchase_id, supplier_id, return_date, total_return_amount,
                         reason_category, reason_details, approval_status, created_by)
                        VALUES (:returnNo, :purchaseId, :supplierId, :returnDate, :amount,
                                :reasonCategory, :reasonDetails, 'PENDING', :createdBy)
                        """)
                        .setParameter("returnNo", returnNo)
                        .setParameter("purchaseId", purchaseId)
                        .setParameter("supplierId", supplierId)
                        .setParameter("returnDate", LocalDateTime.now())
                        .setParameter("amount", amount)
                        .setParameter("reasonCategory",
                                reasonCode == null || reasonCode.isBlank() ? null : reasonCode.trim())
                        .setParameter("reasonDetails",
                                reasonDetails == null || reasonDetails.isBlank() ? null : reasonDetails.trim())
                        .setParameter("createdBy", userId)
                        .executeUpdate();

                Number returnId = (Number) session.createNativeQuery(
                        "SELECT id FROM purchase_returns WHERE return_number = :returnNo")
                        .setParameter("returnNo", returnNo)
                        .uniqueResult();

                session.createNativeQuery("""
                        INSERT INTO user_activity_logs
                        (user_id, activity_type, module, ref_type, ref_id, details_json)
                        VALUES (:userId, 'RETURN_CREATE', 'RETURNS', 'PURCHASE_RETURN', :refId,
                                JSON_OBJECT('return_number', :returnNo, 'purchase_no', :purchaseNo))
                        """)
                        .setParameter("userId", userId)
                        .setParameter("refId", returnId == null ? 0L : returnId.longValue())
                        .setParameter("returnNo", returnNo)
                        .setParameter("purchaseNo", purchaseNo.trim())
                        .executeUpdate();

                tx.commit();
                return returnId == null ? 0L : returnId.longValue();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }
    }

    @Override
    public void approveSalesReturn(String returnNumber, Long userId) {
        updateSalesReturnStatus(returnNumber, "APPROVED", null, userId);
    }

    @Override
    public void rejectSalesReturn(String returnNumber, String rejectionReason, Long userId) {
        updateSalesReturnStatus(returnNumber, "REJECTED", rejectionReason, userId);
    }

    @Override
    public void approvePurchaseReturn(String returnNumber, Long userId) {
        updatePurchaseReturnStatus(returnNumber, "APPROVED", null, userId);
    }

    @Override
    public void rejectPurchaseReturn(String returnNumber, String rejectionReason, Long userId) {
        updatePurchaseReturnStatus(returnNumber, "REJECTED", rejectionReason, userId);
    }

    private void updateSalesReturnStatus(String returnNumber, String status, String reason, Long userId) {
        if (returnNumber == null || returnNumber.isBlank()) {
            throw new IllegalArgumentException("Return number is required.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            HibernateSessionContext.bind(session);
            try {
                requirePermissionFor(session, userId, ModuleId.RETURNS, "edit");
                Object row = session.createNativeQuery("""
                        SELECT id, original_sale_id, approval_status, return_type
                        FROM sales_returns
                        WHERE return_number = :returnNo
                        LIMIT 1
                        """)
                        .setParameter("returnNo", returnNumber.trim())
                        .uniqueResult();
                if (row == null) {
                    throw new IllegalArgumentException("Sales return not found: " + returnNumber);
                }
                Object[] cols = (Object[]) row;
                Long returnId = ((Number) cols[0]).longValue();
                Long saleId = ((Number) cols[1]).longValue();
                String currentStatus = Objects.toString(cols[2], "PENDING").toUpperCase();
                String returnType = Objects.toString(cols[3], "REFUND").toUpperCase();

                if (!"PENDING".equals(currentStatus)) {
                    throw new IllegalStateException("Only pending returns can be processed.");
                }

                if ("APPROVED".equals(status)) {
                    List<?> rows = session.createNativeQuery("""
                            SELECT product_id, qty
                            FROM sale_items
                            WHERE sale_id = :saleId
                            """)
                            .setParameter("saleId", saleId)
                            .list();
                    for (Object itemRow : rows) {
                        Object[] itemCols = (Object[]) itemRow;
                        Long productId = ((Number) itemCols[0]).longValue();
                        BigDecimal qty = new BigDecimal(itemCols[1].toString());
                        inventoryService.recordPurchaseWithinTransaction(
                                new PurchaseStockCommand(productId, qty, returnId, userId,
                                        "Sales return approval: " + returnNumber));
                    }

                    session.createNativeQuery("""
                            UPDATE sales
                            SET payment_status = :paymentStatus
                            WHERE id = :saleId
                            """)
                            .setParameter("paymentStatus", "CREDIT_NOTE".equals(returnType) ? "CREDITED" : "REFUNDED")
                            .setParameter("saleId", saleId)
                            .executeUpdate();
                }

                session.createNativeQuery("""
                        UPDATE sales_returns
                        SET approval_status = :status,
                            rejection_reason = :reason,
                            approved_by = :userId,
                            approved_at = :approvedAt
                        WHERE id = :id
                        """)
                        .setParameter("status", status)
                        .setParameter("reason", reason == null || reason.isBlank() ? null : reason.trim())
                        .setParameter("userId", userId)
                        .setParameter("approvedAt", LocalDateTime.now())
                        .setParameter("id", returnId)
                        .executeUpdate();

                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            } finally {
                HibernateSessionContext.clear();
            }
        }
    }

    private void updatePurchaseReturnStatus(String returnNumber, String status, String reason, Long userId) {
        if (returnNumber == null || returnNumber.isBlank()) {
            throw new IllegalArgumentException("Return number is required.");
        }

        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            HibernateSessionContext.bind(session);
            try {
                requirePermissionFor(session, userId, ModuleId.RETURNS, "edit");
                Object row = session.createNativeQuery("""
                        SELECT id, original_purchase_id, approval_status
                        FROM purchase_returns
                        WHERE return_number = :returnNo
                        LIMIT 1
                        """)
                        .setParameter("returnNo", returnNumber.trim())
                        .uniqueResult();
                if (row == null) {
                    throw new IllegalArgumentException("Purchase return not found: " + returnNumber);
                }
                Object[] cols = (Object[]) row;
                Long returnId = ((Number) cols[0]).longValue();
                Long purchaseId = ((Number) cols[1]).longValue();
                String currentStatus = Objects.toString(cols[2], "PENDING").toUpperCase();
                if (!"PENDING".equals(currentStatus)) {
                    throw new IllegalStateException("Only pending returns can be processed.");
                }

                if ("APPROVED".equals(status)) {
                    List<?> rows = session.createNativeQuery("""
                            SELECT product_id, qty
                            FROM purchase_items
                            WHERE purchase_id = :purchaseId
                            """)
                            .setParameter("purchaseId", purchaseId)
                            .list();
                    for (Object itemRow : rows) {
                        Object[] itemCols = (Object[]) itemRow;
                        Long productId = ((Number) itemCols[0]).longValue();
                        BigDecimal qty = new BigDecimal(itemCols[1].toString());
                        inventoryService.recordSaleWithinTransaction(
                                new SaleStockCommand(productId, qty, returnId, userId,
                                        "Purchase return approval: " + returnNumber));
                    }
                }

                session.createNativeQuery("""
                        UPDATE purchase_returns
                        SET approval_status = :status,
                            rejection_reason = :reason,
                            approved_by = :userId,
                            approved_at = :approvedAt
                        WHERE id = :id
                        """)
                        .setParameter("status", status)
                        .setParameter("reason", reason == null || reason.isBlank() ? null : reason.trim())
                        .setParameter("userId", userId)
                        .setParameter("approvedAt", LocalDateTime.now())
                        .setParameter("id", returnId)
                        .executeUpdate();

                tx.commit();
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            } finally {
                HibernateSessionContext.clear();
            }
        }
    }

    private Long productIdByCode(Session session, String productCode) {
        Number id = (Number) session.createNativeQuery("SELECT id FROM products WHERE product_code = :code")
                .setParameter("code", productCode)
                .uniqueResult();
        if (id == null) {
            throw new IllegalArgumentException("Product code not found: " + productCode);
        }
        return id.longValue();
    }

    private Long categoryIdByName(Session session, String categoryName) {
        if (categoryName == null || categoryName.isBlank()) {
            return null;
        }
        Number id = (Number) session
                .createNativeQuery("SELECT id FROM categories WHERE name = :name AND status = 'ACTIVE' LIMIT 1")
                .setParameter("name", categoryName.trim())
                .uniqueResult();
        if (id == null) {
            throw new IllegalArgumentException("Category not found or inactive: " + categoryName);
        }
        return id.longValue();
    }

    private String generateBarcode(Session session) {
        for (int i = 0; i < 5; i++) {
            String candidate = "BC" + UUID.randomUUID().toString().replace("-", "").substring(0, 12)
                    .toUpperCase();
            Number exists = (Number) session.createNativeQuery("SELECT COUNT(*) FROM products WHERE barcode = :barcode")
                    .setParameter("barcode", candidate)
                    .uniqueResult();
            if (exists == null || exists.longValue() == 0L) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate unique barcode.");
    }

    private void assertBarcodeUnique(Session session, String barcode, String productCodeToExclude) {
        Number count = (Number) session.createNativeQuery(
                """
                        SELECT COUNT(*)
                        FROM products
                        WHERE barcode = :barcode
                          AND (:code IS NULL OR product_code <> :code)
                        """)
                .setParameter("barcode", barcode)
                .setParameter("code", productCodeToExclude == null || productCodeToExclude.isBlank() ? null
                        : productCodeToExclude.trim())
                .uniqueResult();
        if (count != null && count.longValue() > 0L) {
            throw new IllegalArgumentException("Barcode already exists: " + barcode);
        }
    }

    private Long requireBulkProductId(Session session, String bulkCode) {
        if (bulkCode == null || bulkCode.isBlank()) {
            throw new IllegalArgumentException("Linked bulk product code is required for packed products.");
        }
        Object row = session.createNativeQuery(
                """
                        SELECT id, product_type
                        FROM products
                        WHERE product_code = :code
                        LIMIT 1
                        """)
                .setParameter("code", bulkCode.trim())
                .uniqueResult();
        if (row == null) {
            throw new IllegalArgumentException("Linked bulk product code not found: " + bulkCode);
        }
        Object[] cols = (Object[]) row;
        String type = cols[1] == null ? "" : cols[1].toString();
        if (!"BULK".equalsIgnoreCase(type)) {
            throw new IllegalArgumentException("Linked source product must be BULK: " + bulkCode);
        }
        return ((Number) cols[0]).longValue();
    }

    private void upsertConversionRuleForPacked(Session session, Long sourceId, Long targetId, BigDecimal ratio,
            Long userId) {
        session.createNativeQuery("UPDATE conversion_rules SET is_active = 0 WHERE target_product_id = :targetId")
                .setParameter("targetId", targetId)
                .executeUpdate();

        Number existingPair = (Number) session.createNativeQuery(
                """
                        SELECT id
                        FROM conversion_rules
                        WHERE source_product_id = :sourceId
                          AND target_product_id = :targetId
                        LIMIT 1
                        """)
                .setParameter("sourceId", sourceId)
                .setParameter("targetId", targetId)
                .uniqueResult();

        if (existingPair == null) {
            session.createNativeQuery(
                    """
                            INSERT INTO conversion_rules
                            (source_product_id, target_product_id, source_qty_per_batch, target_qty_per_batch, ratio_decimal, is_active, created_by)
                            VALUES (:sourceId, :targetId, :sourceQty, 1, :ratio, 1, :userId)
                            """)
                    .setParameter("sourceId", sourceId)
                    .setParameter("targetId", targetId)
                    .setParameter("sourceQty", ratio)
                    .setParameter("ratio", ratio)
                    .setParameter("userId", userId)
                    .executeUpdate();
        } else {
            session.createNativeQuery(
                    """
                            UPDATE conversion_rules
                            SET source_qty_per_batch = :sourceQty,
                                target_qty_per_batch = 1,
                                ratio_decimal = :ratio,
                                is_active = 1
                            WHERE id = :id
                            """)
                    .setParameter("sourceQty", ratio)
                    .setParameter("ratio", ratio)
                    .setParameter("id", existingPair.longValue())
                    .executeUpdate();
        }
    }

    private BigDecimal taxRate(Session session) {
        Object value = session.createNativeQuery("SELECT value_text FROM settings WHERE `key` = 'tax.rate' LIMIT 1")
                .uniqueResult();
        if (value == null) {
            return BigDecimal.ZERO;
        }

        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    private String generateNextCode(Session session, String tableName, String columnName, String prefix) {
        String pattern = "^" + prefix + "-[0-9]+$";
        Number max = (Number) session.createNativeQuery(
                "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(" + columnName + ", '-', -1) AS UNSIGNED)), 0) "
                        + "FROM " + tableName + " WHERE " + columnName + " REGEXP :pattern")
                .setParameter("pattern", pattern)
                .uniqueResult();

        long next = (max == null ? 0L : max.longValue()) + 1L;
        String candidate = formatCode(prefix, next);
        while (existsCode(session, tableName, columnName, candidate)) {
            next++;
            candidate = formatCode(prefix, next);
        }
        return candidate;
    }

    private String generateNextProductCode(Session session) {
        Number nextAutoIncrement = (Number) session.createNativeQuery(
                """
                        SELECT COALESCE(AUTO_INCREMENT, 1)
                        FROM information_schema.TABLES
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'products'
                                """)
                .uniqueResult();
        long next = nextAutoIncrement == null ? 1L : nextAutoIncrement.longValue();
        String candidate = "PRD" + String.format("%04d", next);
        while (existsCode(session, "products", "product_code", candidate)) {
            next++;
            candidate = "PRD" + String.format("%04d", next);
        }
        return candidate;
    }

    private boolean isDuplicateKey(RuntimeException ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof ConstraintViolationException
                    || current instanceof SQLIntegrityConstraintViolationException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && message.toLowerCase().contains("duplicate")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String formatCode(String prefix, long value) {
        return prefix + "-" + String.format("%05d", value);
    }

    private boolean existsCode(Session session, String tableName, String columnName, String code) {
        Number count = (Number) session.createNativeQuery(
                "SELECT COUNT(*) FROM " + tableName + " WHERE " + columnName + " = :code")
                .setParameter("code", code)
                .uniqueResult();
        return count != null && count.longValue() > 0;
    }

    private Long supplierIdByCode(Session session, String supplierCode) {
        Number id = (Number) session.createNativeQuery("SELECT id FROM suppliers WHERE supplier_code = :code")
                .setParameter("code", supplierCode)
                .uniqueResult();
        if (id == null) {
            throw new IllegalArgumentException("Supplier code not found: " + supplierCode);
        }
        return id.longValue();
    }

    private void validateProductPayload(String code, String name, String productType, BigDecimal stock,
            BigDecimal price) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Product code is required.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required.");
        }
        if (!"NORMAL".equals(productType) && !"BULK".equals(productType) && !"PACKED".equals(productType)) {
            throw new IllegalArgumentException("Product type must be one of: NORMAL, BULK, PACKED.");
        }
        if (stock == null || stock.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
    }

    private void validateProductMasterPayload(String code, String name, String productType, String unit,
            BigDecimal costPrice, BigDecimal sellingPrice, BigDecimal minStock, BigDecimal stock) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Product code is required.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required.");
        }
        if (!"NORMAL".equals(productType) && !"BULK".equals(productType) && !"PACKED".equals(productType)) {
            throw new IllegalArgumentException("Product type must be one of: NORMAL, BULK, PACKED.");
        }
        if (unit == null || unit.isBlank()) {
            throw new IllegalArgumentException("Unit is required.");
        }
        if (costPrice == null || costPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Cost price cannot be negative.");
        }
        if (sellingPrice == null || sellingPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Selling price cannot be negative.");
        }
        if (minStock == null || minStock.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Minimum stock cannot be negative.");
        }
        if (stock == null || stock.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
    }

    private void validateSupplierPayload(String supplierCode, String supplierName, String phone, String email) {
        if (supplierCode == null || supplierCode.isBlank()) {
            throw new IllegalArgumentException("Supplier code is required.");
        }
        if (supplierName == null || supplierName.isBlank()) {
            throw new IllegalArgumentException("Supplier name is required.");
        }
        if (!phone.isBlank() && !isValidPhone(phone)) {
            throw new IllegalArgumentException("Invalid phone number format.");
        }
        if (!email.isBlank() && !isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email format.");
        }
    }

    private void validatePurchaseItem(PurchaseItemInput item) {
        if (item == null) {
            throw new IllegalArgumentException("Purchase item cannot be empty.");
        }
        if (item.productCode() == null || item.productCode().isBlank()) {
            throw new IllegalArgumentException("Product code is required for each purchase item.");
        }
        if (item.quantity() == null || item.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if (item.unitCost() == null || item.unitCost().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Cost price must be greater than zero.");
        }
    }

    private void validateCustomerPayload(String customerCode, String customerName, String phone, String email) {
        if (customerCode == null || customerCode.isBlank()) {
            throw new IllegalArgumentException("Customer code is required.");
        }
        if (customerName == null || customerName.isBlank()) {
            throw new IllegalArgumentException("Customer name is required.");
        }
        if (!phone.isBlank() && !isValidPhone(phone)) {
            throw new IllegalArgumentException("Invalid phone number format.");
        }
        if (!email.isBlank() && !isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email format.");
        }
    }

    private void validateConversionRulePayload(Session session, Long sourceId, Long targetId, BigDecimal ratio) {
        if (ratio == null || ratio.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Conversion quantity must be greater than zero.");
        }
        String sourceType = Objects.toString(session.createNativeQuery(
                "SELECT product_type FROM products WHERE id = :id")
                .setParameter("id", sourceId)
                .uniqueResult(), "");
        String targetType = Objects.toString(session.createNativeQuery(
                "SELECT product_type FROM products WHERE id = :id")
                .setParameter("id", targetId)
                .uniqueResult(), "");

        if (!"BULK".equalsIgnoreCase(sourceType)) {
            throw new IllegalArgumentException("Bulk product must be type BULK.");
        }
        if (!"PACKED".equalsIgnoreCase(targetType)) {
            throw new IllegalArgumentException("Retail product must be type PACKED.");
        }
        if (Objects.equals(sourceId, targetId)) {
            throw new IllegalArgumentException("Bulk and retail product cannot be the same.");
        }
    }

    private void deactivateConversionRulesForTarget(Session session, Long targetProductId) {
        session.createNativeQuery("UPDATE conversion_rules SET is_active = 0 WHERE target_product_id = :targetId")
                .setParameter("targetId", targetProductId)
                .executeUpdate();
    }

    private boolean isValidPhone(String phone) {
        return phone.matches("^[+]?[0-9]{7,15}$");
    }

    private boolean isValidEmail(String email) {
        return email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}$");
    }

    private long userReferenceCount(Session session, Long userId) {
        long total = 0;

        total += toLong(session.createNativeQuery("SELECT COUNT(*) FROM sales WHERE created_by = :id")
                .setParameter("id", userId)
                .uniqueResult());
        total += toLong(session.createNativeQuery("SELECT COUNT(*) FROM purchases WHERE created_by = :id")
                .setParameter("id", userId)
                .uniqueResult());
        total += toLong(session
                .createNativeQuery("SELECT COUNT(*) FROM stock_adjustments WHERE created_by = :id OR approved_by = :id")
                .setParameter("id", userId)
                .uniqueResult());
        total += toLong(session.createNativeQuery("SELECT COUNT(*) FROM stock_movements WHERE created_by = :id")
                .setParameter("id", userId)
                .uniqueResult());
        total += toLong(session
                .createNativeQuery("SELECT COUNT(*) FROM stock_conversions WHERE created_by = :id OR updated_by = :id")
                .setParameter("id", userId)
                .uniqueResult());
        total += toLong(session.createNativeQuery("SELECT COUNT(*) FROM conversion_rules WHERE created_by = :id")
                .setParameter("id", userId)
                .uniqueResult());
        total += toLong(session.createNativeQuery("SELECT COUNT(*) FROM user_activity_logs WHERE user_id = :id")
                .setParameter("id", userId)
                .uniqueResult());

        return total;
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private void validateUserPayload(String fullName, String username, String email, String password, String roleName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (password != null && password.isBlank()) {
            throw new IllegalArgumentException("Password cannot be blank.");
        }
        if (password != null && password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        if (email != null && !email.isBlank() && !isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email format.");
        }
        if (roleName == null || roleName.isBlank()) {
            throw new IllegalArgumentException("Role is required.");
        }
    }

    private Long roleIdByName(Session session, String roleName) {
        Number roleId = (Number) session.createNativeQuery("SELECT id FROM roles WHERE UPPER(name) = :name LIMIT 1")
                .setParameter("name", roleName.trim().toUpperCase())
                .uniqueResult();
        if (roleId != null) {
            return roleId.longValue();
        }

        session.createNativeQuery("INSERT INTO roles (name, description, is_system_role) VALUES (:name, :desc, 0)")
                .setParameter("name", roleName.trim().toUpperCase())
                .setParameter("desc", "Custom role")
                .executeUpdate();

        Number created = (Number) session.createNativeQuery("SELECT id FROM roles WHERE UPPER(name) = :name LIMIT 1")
                .setParameter("name", roleName.trim().toUpperCase())
                .uniqueResult();
        if (created == null) {
            throw new IllegalStateException("Failed to create role: " + roleName);
        }
        return created.longValue();
    }

    private void syncUserPermissionOverrides(Session session, Long targetUserId, String allowedCsv, String deniedCsv) {
        session.createNativeQuery("DELETE FROM user_permissions WHERE user_id = :userId")
                .setParameter("userId", targetUserId)
                .executeUpdate();

        Set<String> allowed = parsePermissionCodes(allowedCsv);
        Set<String> denied = parsePermissionCodes(deniedCsv);
        denied.removeAll(allowed);

        for (String code : allowed) {
            Number permId = permissionIdByCode(session, code);
            if (permId == null) {
                continue;
            }
            session.createNativeQuery("""
                    INSERT INTO user_permissions (user_id, permission_id, is_allowed)
                    VALUES (:userId, :permissionId, 1)
                    """)
                    .setParameter("userId", targetUserId)
                    .setParameter("permissionId", permId.longValue())
                    .executeUpdate();
        }

        for (String code : denied) {
            Number permId = permissionIdByCode(session, code);
            if (permId == null) {
                continue;
            }
            session.createNativeQuery("""
                    INSERT INTO user_permissions (user_id, permission_id, is_allowed)
                    VALUES (:userId, :permissionId, 0)
                    """)
                    .setParameter("userId", targetUserId)
                    .setParameter("permissionId", permId.longValue())
                    .executeUpdate();
        }
    }

    private Number permissionIdByCode(Session session, String permissionCode) {
        return (Number) session.createNativeQuery("SELECT id FROM permissions WHERE code = :code LIMIT 1")
                .setParameter("code", permissionCode)
                .uniqueResult();
    }

    private Set<String> parsePermissionCodes(String csv) {
        Set<String> codes = new HashSet<>();
        if (csv == null || csv.isBlank()) {
            return codes;
        }
        for (String token : csv.split(",")) {
            String code = token == null ? "" : token.trim();
            if (!code.isBlank()) {
                codes.add(code);
            }
        }
        return codes;
    }

    public Long submitPettyCash(Long userId, BigDecimal openingAmount, String notes) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                assertCashierRole(session, userId);

                Object existing = session.createNativeQuery("""
                        SELECT id, status
                        FROM cash_register
                        WHERE user_id = :userId
                          AND DATE(open_time) = CURDATE()
                        LIMIT 1
                        """)
                        .setParameter("userId", userId)
                        .uniqueResult();

                Long registerId;
                if (existing == null) {
                    session.createNativeQuery("""
                            INSERT INTO cash_register (user_id, opening_amount, status, open_notes, open_time)
                            VALUES (:userId, :amount, 'pending_open', :notes, CURRENT_TIMESTAMP)
                            """)
                            .setParameter("userId", userId)
                            .setParameter("amount", openingAmount)
                            .setParameter("notes", notes == null ? "" : notes)
                            .executeUpdate();
                    Object inserted = session.createNativeQuery("SELECT LAST_INSERT_ID()").uniqueResult();
                    registerId = inserted instanceof Number ? ((Number) inserted).longValue() : 0L;
                } else {
                    Object[] cols = (Object[]) existing;
                    registerId = ((Number) cols[0]).longValue();
                    String status = Objects.toString(cols[1], "");
                    if ("approved_open".equalsIgnoreCase(status)
                            || "pending_open".equalsIgnoreCase(status)
                            || "pending_close".equalsIgnoreCase(status)
                            || "approved_close".equalsIgnoreCase(status)) {
                        throw new IllegalStateException("Opening cash already submitted for today.");
                    }

                    session.createNativeQuery("""
                            UPDATE cash_register
                            SET opening_amount = :amount,
                                open_notes = :notes,
                                status = 'pending_open',
                                approved_open_by = NULL,
                                approved_close_by = NULL,
                                closing_amount = NULL,
                                expected_amount = NULL,
                                difference_amount = NULL,
                                close_notes = NULL,
                                close_time = NULL,
                                open_time = CURRENT_TIMESTAMP
                            WHERE id = :id
                            """)
                            .setParameter("id", registerId)
                            .setParameter("amount", openingAmount)
                            .setParameter("notes", notes == null ? "" : notes)
                            .executeUpdate();
                }

                session.createNativeQuery("""
                        INSERT INTO user_activity_logs (user_id, activity_type, module, ref_type, ref_id, details_json)
                        VALUES (:userId, 'REGISTER_OPEN_SUBMIT', 'PETTY_CASH', 'CASH_REGISTER', :refId,
                                JSON_OBJECT('opening_amount', :amount, 'status', 'pending_open'))
                        """)
                        .setParameter("userId", userId)
                        .setParameter("refId", registerId)
                        .setParameter("amount", openingAmount)
                        .executeUpdate();

                tx.commit();
                return registerId;
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }
    }

    @Override
    public Long createCashierShift(Long cashierUserId, BigDecimal openingAmount, String notes, Long requestedBy) {
        throw new IllegalStateException(
                "Only cashier users can submit petty cash opening. Use cashier account to start shift.");
    }

    public void approvePettyCash(Long pettyCashId, Long approvedBy) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                assertPermissionByCode(session, approvedBy, "petty_cash:approve");

                session.createNativeQuery("""
                        UPDATE cash_register
                        SET status = 'approved_open', approved_open_by = :approvedBy
                                WHERE id = :id
                          AND status = 'pending_open'
                                """)
                        .setParameter("id", pettyCashId)
                        .setParameter("approvedBy", approvedBy)
                        .executeUpdate();

                session.createNativeQuery("""
                        INSERT INTO user_activity_logs (user_id, activity_type, module, ref_type, ref_id, details_json)
                        VALUES (:userId, 'REGISTER_OPEN_APPROVE', 'PETTY_CASH', 'CASH_REGISTER', :refId,
                            JSON_OBJECT('status', 'approved_open'))
                        """)
                        .setParameter("userId", approvedBy)
                        .setParameter("refId", pettyCashId)
                        .executeUpdate();

                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public void rejectPettyCash(Long pettyCashId) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                session.createNativeQuery("""
                        UPDATE cash_register
                        SET status = 'rejected', approved_open_by = NULL
                        WHERE id = :id
                          AND status = 'pending_open'
                        """)
                        .setParameter("id", pettyCashId)
                        .executeUpdate();

                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }
    }

    public void closePettyCash(Long pettyCashId, BigDecimal closingAmount) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                Object row = session.createNativeQuery("""
                        SELECT user_id, opening_amount
                        FROM cash_register
                        WHERE id = :id
                        """)
                        .setParameter("id", pettyCashId)
                        .uniqueResult();
                if (row == null) {
                    throw new IllegalStateException("Cash register entry not found.");
                }
                Object[] cols = (Object[]) row;
                Long userId = ((Number) cols[0]).longValue();
                BigDecimal opening = toDecimal(cols[1]);
                BigDecimal expected = computeExpectedCash(session, userId, opening);
                BigDecimal difference = closingAmount.subtract(expected).setScale(2, RoundingMode.HALF_UP);

                session.createNativeQuery("""
                        UPDATE cash_register
                        SET closing_amount = :amount,
                            expected_amount = :expected,
                            difference_amount = :difference,
                            status = 'pending_close',
                            close_time = CURRENT_TIMESTAMP
                        WHERE id = :id
                          AND status = 'approved_open'
                        """)
                        .setParameter("id", pettyCashId)
                        .setParameter("amount", closingAmount)
                        .setParameter("expected", expected)
                        .setParameter("difference", difference)
                        .executeUpdate();

                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }
    }

    @Override
    public Long requestCloseRegister(Long userId, BigDecimal closingAmount, String notes) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                assertCashierRole(session, userId);

                Object row = session.createNativeQuery("""
                        SELECT id, opening_amount
                        FROM cash_register
                        WHERE user_id = :userId
                          AND DATE(open_time) = CURDATE()
                          AND status = 'approved_open'
                        LIMIT 1
                        """)
                        .setParameter("userId", userId)
                        .uniqueResult();
                if (row == null) {
                    throw new IllegalStateException("Opening cash must be approved before requesting logout.");
                }

                Object[] cols = (Object[]) row;
                Long registerId = ((Number) cols[0]).longValue();
                BigDecimal opening = toDecimal(cols[1]);
                BigDecimal expected = computeExpectedCash(session, userId, opening);
                BigDecimal difference = closingAmount.subtract(expected).setScale(2, RoundingMode.HALF_UP);

                session.createNativeQuery("""
                        UPDATE cash_register
                        SET closing_amount = :closing,
                            expected_amount = :expected,
                            difference_amount = :difference,
                            close_notes = :notes,
                            close_time = CURRENT_TIMESTAMP,
                            status = 'pending_close'
                        WHERE id = :id
                        """)
                        .setParameter("id", registerId)
                        .setParameter("closing", closingAmount)
                        .setParameter("expected", expected)
                        .setParameter("difference", difference)
                        .setParameter("notes", notes == null ? "" : notes)
                        .executeUpdate();

                session.createNativeQuery(
                        """
                                INSERT INTO user_activity_logs (user_id, activity_type, module, ref_type, ref_id, details_json)
                                VALUES (:userId, 'REGISTER_CLOSE_REQUEST', 'PETTY_CASH', 'CASH_REGISTER', :refId,
                                        JSON_OBJECT('closing_amount', :closing, 'expected_amount', :expected, 'difference', :difference))
                                """)
                        .setParameter("userId", userId)
                        .setParameter("refId", registerId)
                        .setParameter("closing", closingAmount)
                        .setParameter("expected", expected)
                        .setParameter("difference", difference)
                        .executeUpdate();

                tx.commit();
                return registerId;
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }
    }

    @Override
    public void approveCloseRegister(Long registerId, Long approvedBy) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                assertPermissionByCode(session, approvedBy, "petty_cash:approve_close");

                session.createNativeQuery("""
                        UPDATE cash_register
                        SET status = 'approved_close', approved_close_by = :approvedBy
                        WHERE id = :id
                          AND status = 'pending_close'
                        """)
                        .setParameter("id", registerId)
                        .setParameter("approvedBy", approvedBy)
                        .executeUpdate();

                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }
    }

    @Override
    public void rejectCloseRegister(Long registerId, Long approvedBy) {
        try (Session session = HibernateUtil.sessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                assertPermissionByCode(session, approvedBy, "petty_cash:approve_close");

                session.createNativeQuery("""
                        UPDATE cash_register
                        SET status = 'approved_open',
                            closing_amount = NULL,
                            expected_amount = NULL,
                            difference_amount = NULL,
                            close_notes = NULL,
                            close_time = NULL,
                            approved_close_by = NULL
                        WHERE id = :id
                          AND status = 'pending_close'
                        """)
                        .setParameter("id", registerId)
                        .executeUpdate();

                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }
    }

    private void createProduction(Session session, List<String> values, Long userId) {
        ProductionPayload payload = parseProductionPayload(session, values, null);
        validateProductionPayload(session, payload, null);

        session.createNativeQuery("""
                INSERT INTO production
                (production_no, batch_no, production_at, production_type, status,
                 finished_product_id, finished_product_code, finished_product_name, finished_barcode,
                 finished_category, finished_unit, selling_unit, qty_produced,
                 packed_date, expiry_date, image_path, notes,
                 packaging_cost, labor_cost, transport_cost, utility_cost, other_cost,
                 raw_material_cost, total_production_cost, cost_per_unit,
                 suggested_selling_price, profit_margin_pct,
                 wastage_qty, wastage_type, wastage_reason,
                 branch_name, approved_by, created_by)
                VALUES
                (:productionNo, :batchNo, :productionAt, :productionType, :status,
                 :finishedProductId, :finishedCode, :finishedName, :finishedBarcode,
                 :finishedCategory, :finishedUnit, :sellingUnit, :qtyProduced,
                 :packedDate, :expiryDate, :imagePath, :notes,
                 :packagingCost, :laborCost, :transportCost, :utilityCost, :otherCost,
                 :rawCost, :totalCost, :costPerUnit,
                 :suggestedSellingPrice, :profitMargin,
                 :wastageQty, :wastageType, :wastageReason,
                 :branchName, :approvedBy, :createdBy)
                """)
                .setParameter("productionNo", payload.productionNo)
                .setParameter("batchNo", payload.batchNo)
                .setParameter("productionAt", payload.productionAt)
                .setParameter("productionType", payload.productionType)
                .setParameter("status", payload.status)
                .setParameter("finishedProductId", payload.finishedProductId)
                .setParameter("finishedCode", payload.finishedProductCode)
                .setParameter("finishedName", payload.finishedProductName)
                .setParameter("finishedBarcode", payload.finishedBarcode.isBlank() ? null : payload.finishedBarcode)
                .setParameter("finishedCategory", payload.finishedCategory.isBlank() ? null : payload.finishedCategory)
                .setParameter("finishedUnit", payload.finishedUnit)
                .setParameter("sellingUnit", payload.sellingUnit)
                .setParameter("qtyProduced", payload.qtyProduced)
                .setParameter("packedDate", payload.packedDate)
                .setParameter("expiryDate", payload.expiryDate)
                .setParameter("imagePath", payload.imagePath.isBlank() ? null : payload.imagePath)
                .setParameter("notes", payload.notes.isBlank() ? null : payload.notes)
                .setParameter("packagingCost", payload.packagingCost)
                .setParameter("laborCost", payload.laborCost)
                .setParameter("transportCost", payload.transportCost)
                .setParameter("utilityCost", payload.utilityCost)
                .setParameter("otherCost", payload.otherCost)
                .setParameter("rawCost", payload.rawMaterialCost)
                .setParameter("totalCost", payload.totalProductionCost)
                .setParameter("costPerUnit", payload.costPerUnit)
                .setParameter("suggestedSellingPrice", payload.suggestedSellingPrice)
                .setParameter("profitMargin", payload.profitMarginPct)
                .setParameter("wastageQty", payload.wastageQty)
                .setParameter("wastageType", payload.wastageType.isBlank() ? null : payload.wastageType)
                .setParameter("wastageReason", payload.wastageReason.isBlank() ? null : payload.wastageReason)
                .setParameter("branchName", payload.branchName.isBlank() ? null : payload.branchName)
                .setParameter("approvedBy", payload.approvedBy)
                .setParameter("createdBy", userId)
                .executeUpdate();

        Long productionId = toLong(session.createNativeQuery("SELECT LAST_INSERT_ID()").uniqueResult());
        insertProductionItems(session, productionId, payload.rawItems);
        if ("COMPLETED".equalsIgnoreCase(payload.status)) {
            applyProductionStockImpact(session, productionId, payload, userId, false);
        }
    }

    private void updateProduction(Session session, String key, List<String> values, Long userId) {
        Object row = session.createNativeQuery("""
                SELECT id, status, production_no, batch_no,
                       finished_product_id, qty_produced, wastage_qty
                FROM production
                WHERE production_no = :key
                LIMIT 1
                """)
                .setParameter("key", key)
                .uniqueResult();
        if (row == null) {
            throw new IllegalArgumentException("Production record not found: " + key);
        }

        Object[] cols = (Object[]) row;
        Long productionId = ((Number) cols[0]).longValue();
        String oldStatus = Objects.toString(cols[1], "DRAFT");

        List<RawMaterialUsage> oldItems = loadProductionRawItems(session, productionId);
        if ("COMPLETED".equalsIgnoreCase(oldStatus)) {
            ProductionPayload oldPayload = new ProductionPayload(
                    Objects.toString(cols[2], ""),
                    Objects.toString(cols[3], ""),
                    LocalDateTime.now(),
                    "Manufacturing",
                    oldStatus,
                    ((Number) cols[4]).longValue(),
                    "",
                    "",
                    "",
                    "",
                    "unit",
                    "unit",
                    toDecimal(cols[5]),
                    null,
                    null,
                    "",
                    "",
                    oldItems,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    toDecimal(cols[6]),
                    "",
                    "",
                    "",
                    null,
                    "");
            applyProductionStockImpact(session, productionId, oldPayload, userId, true);
        }

        ProductionPayload payload = parseProductionPayload(session, values, key);
        validateProductionPayload(session, payload, productionId);

        session.createNativeQuery("""
                UPDATE production
                SET batch_no = :batchNo,
                    production_at = :productionAt,
                    production_type = :productionType,
                    status = :status,
                    finished_product_id = :finishedProductId,
                    finished_product_code = :finishedCode,
                    finished_product_name = :finishedName,
                    finished_barcode = :finishedBarcode,
                    finished_category = :finishedCategory,
                    finished_unit = :finishedUnit,
                    selling_unit = :sellingUnit,
                    qty_produced = :qtyProduced,
                    packed_date = :packedDate,
                    expiry_date = :expiryDate,
                    image_path = :imagePath,
                    notes = :notes,
                    packaging_cost = :packagingCost,
                    labor_cost = :laborCost,
                    transport_cost = :transportCost,
                    utility_cost = :utilityCost,
                    other_cost = :otherCost,
                    raw_material_cost = :rawCost,
                    total_production_cost = :totalCost,
                    cost_per_unit = :costPerUnit,
                    suggested_selling_price = :suggestedSellingPrice,
                    profit_margin_pct = :profitMargin,
                    wastage_qty = :wastageQty,
                    wastage_type = :wastageType,
                    wastage_reason = :wastageReason,
                    branch_name = :branchName,
                    approved_by = :approvedBy,
                    updated_by = :updatedBy,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :id
                """)
                .setParameter("id", productionId)
                .setParameter("batchNo", payload.batchNo)
                .setParameter("productionAt", payload.productionAt)
                .setParameter("productionType", payload.productionType)
                .setParameter("status", payload.status)
                .setParameter("finishedProductId", payload.finishedProductId)
                .setParameter("finishedCode", payload.finishedProductCode)
                .setParameter("finishedName", payload.finishedProductName)
                .setParameter("finishedBarcode", payload.finishedBarcode.isBlank() ? null : payload.finishedBarcode)
                .setParameter("finishedCategory", payload.finishedCategory.isBlank() ? null : payload.finishedCategory)
                .setParameter("finishedUnit", payload.finishedUnit)
                .setParameter("sellingUnit", payload.sellingUnit)
                .setParameter("qtyProduced", payload.qtyProduced)
                .setParameter("packedDate", payload.packedDate)
                .setParameter("expiryDate", payload.expiryDate)
                .setParameter("imagePath", payload.imagePath.isBlank() ? null : payload.imagePath)
                .setParameter("notes", payload.notes.isBlank() ? null : payload.notes)
                .setParameter("packagingCost", payload.packagingCost)
                .setParameter("laborCost", payload.laborCost)
                .setParameter("transportCost", payload.transportCost)
                .setParameter("utilityCost", payload.utilityCost)
                .setParameter("otherCost", payload.otherCost)
                .setParameter("rawCost", payload.rawMaterialCost)
                .setParameter("totalCost", payload.totalProductionCost)
                .setParameter("costPerUnit", payload.costPerUnit)
                .setParameter("suggestedSellingPrice", payload.suggestedSellingPrice)
                .setParameter("profitMargin", payload.profitMarginPct)
                .setParameter("wastageQty", payload.wastageQty)
                .setParameter("wastageType", payload.wastageType.isBlank() ? null : payload.wastageType)
                .setParameter("wastageReason", payload.wastageReason.isBlank() ? null : payload.wastageReason)
                .setParameter("branchName", payload.branchName.isBlank() ? null : payload.branchName)
                .setParameter("approvedBy", payload.approvedBy)
                .setParameter("updatedBy", userId)
                .executeUpdate();

        session.createNativeQuery("DELETE FROM production_items WHERE production_id = :id")
                .setParameter("id", productionId)
                .executeUpdate();
        session.createNativeQuery("DELETE FROM wastage WHERE production_id = :id")
                .setParameter("id", productionId)
                .executeUpdate();
        insertProductionItems(session, productionId, payload.rawItems);

        if ("COMPLETED".equalsIgnoreCase(payload.status)) {
            applyProductionStockImpact(session, productionId, payload, userId, false);
        }
    }

    private void deleteProduction(Session session, String key, Long userId) {
        Object row = session.createNativeQuery("""
                SELECT id, status, finished_product_id, qty_produced, wastage_qty,
                       production_no, batch_no
                FROM production
                WHERE production_no = :key
                LIMIT 1
                """)
                .setParameter("key", key)
                .uniqueResult();
        if (row == null) {
            throw new IllegalArgumentException("Production record not found: " + key);
        }

        Object[] cols = (Object[]) row;
        Long productionId = ((Number) cols[0]).longValue();
        String status = Objects.toString(cols[1], "DRAFT");

        if ("COMPLETED".equalsIgnoreCase(status) && !isPrivilegedUser(session, userId)) {
            throw new IllegalStateException(
                    "Completed production cannot be deleted without authorization.");
        }

        if ("COMPLETED".equalsIgnoreCase(status)) {
            ProductionPayload completed = new ProductionPayload(
                    Objects.toString(cols[5], ""),
                    Objects.toString(cols[6], ""),
                    LocalDateTime.now(),
                    "Manufacturing",
                    status,
                    ((Number) cols[2]).longValue(),
                    "",
                    "",
                    "",
                    "",
                    "unit",
                    "unit",
                    toDecimal(cols[3]),
                    null,
                    null,
                    "",
                    "",
                    loadProductionRawItems(session, productionId),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    toDecimal(cols[4]),
                    "",
                    "",
                    "",
                    null,
                    "");
            applyProductionStockImpact(session, productionId, completed, userId, true);
        }

        session.createNativeQuery("DELETE FROM production_items WHERE production_id = :id")
                .setParameter("id", productionId)
                .executeUpdate();
        session.createNativeQuery("DELETE FROM wastage WHERE production_id = :id")
                .setParameter("id", productionId)
                .executeUpdate();
        session.createNativeQuery("DELETE FROM approvals WHERE ref_type = 'PRODUCTION' AND ref_id = :id")
                .setParameter("id", productionId)
                .executeUpdate();
        session.createNativeQuery("DELETE FROM production WHERE id = :id")
                .setParameter("id", productionId)
                .executeUpdate();
    }

    private void applyProductionStockImpact(Session session, Long productionId, ProductionPayload payload, Long userId,
            boolean reverse) {
        BigDecimal direction = reverse ? BigDecimal.valueOf(-1) : BigDecimal.ONE;

        for (RawMaterialUsage item : payload.rawItems) {
            BigDecimal qty = item.qtyRequired.multiply(direction);
            if (qty.compareTo(BigDecimal.ZERO) > 0) {
                session.createNativeQuery("""
                        UPDATE products
                        SET current_stock = current_stock + :qty
                        WHERE id = :productId
                        """)
                        .setParameter("productId", item.productId)
                        .setParameter("qty", qty)
                        .executeUpdate();
            } else {
                Number affected = (Number) session.createNativeQuery("""
                        UPDATE products
                        SET current_stock = current_stock - :qty
                        WHERE id = :productId
                          AND current_stock >= :qty
                        """)
                        .setParameter("productId", item.productId)
                        .setParameter("qty", qty.abs())
                        .executeUpdate();
                if (affected == null || affected.intValue() == 0) {
                    throw new IllegalStateException("Insufficient raw material stock for " + item.rawMaterialCode);
                }
            }

            BigDecimal balance = toDecimal(
                    session.createNativeQuery("SELECT current_stock FROM products WHERE id = :id")
                            .setParameter("id", item.productId)
                            .uniqueResult());

            session.createNativeQuery("""
                    INSERT INTO stock_movements (product_id, movement_type, qty_in, qty_out, balance_after,
                                                 ref_type, ref_id, reason, created_by)
                    VALUES (:productId, :movementType, :qtyIn, :qtyOut, :balance,
                            'PRODUCTION', :refId, :reason, :userId)
                    """)
                    .setParameter("productId", item.productId)
                    .setParameter("movementType", reverse ? "PRODUCTION_REVERSAL" : "PRODUCTION_USAGE")
                    .setParameter("qtyIn", qty.compareTo(BigDecimal.ZERO) > 0 ? qty : BigDecimal.ZERO)
                    .setParameter("qtyOut", qty.compareTo(BigDecimal.ZERO) < 0 ? qty.abs() : BigDecimal.ZERO)
                    .setParameter("balance", balance)
                    .setParameter("refId", productionId)
                    .setParameter("reason", reverse ? "Production reversal raw material restore"
                            : "Production raw material deduction")
                    .setParameter("userId", userId)
                    .executeUpdate();
        }

        BigDecimal producedQty = payload.qtyProduced.multiply(direction);
        BigDecimal wastageQty = payload.wastageQty.multiply(direction);

        if (producedQty.compareTo(BigDecimal.ZERO) > 0) {
            session.createNativeQuery("""
                    UPDATE products
                    SET current_stock = current_stock + :qty
                    WHERE id = :id
                    """)
                    .setParameter("id", payload.finishedProductId)
                    .setParameter("qty", producedQty)
                    .executeUpdate();
        } else if (producedQty.compareTo(BigDecimal.ZERO) < 0) {
            Number affected = (Number) session.createNativeQuery("""
                    UPDATE products
                    SET current_stock = current_stock - :qty
                    WHERE id = :id
                      AND current_stock >= :qty
                    """)
                    .setParameter("id", payload.finishedProductId)
                    .setParameter("qty", producedQty.abs())
                    .executeUpdate();
            if (affected == null || affected.intValue() == 0) {
                throw new IllegalStateException(
                        "Cannot reverse completed production because finished stock has already been consumed.");
            }
        }

        if (wastageQty.compareTo(BigDecimal.ZERO) != 0) {
            if (wastageQty.compareTo(BigDecimal.ZERO) > 0) {
                Number affected = (Number) session.createNativeQuery("""
                        UPDATE products
                        SET current_stock = current_stock - :qty
                        WHERE id = :id
                          AND current_stock >= :qty
                        """)
                        .setParameter("id", payload.finishedProductId)
                        .setParameter("qty", wastageQty)
                        .executeUpdate();
                if (affected == null || affected.intValue() == 0) {
                    throw new IllegalStateException("Finished stock is not enough to register wastage.");
                }
            } else {
                session.createNativeQuery("""
                        UPDATE products
                        SET current_stock = current_stock + :qty
                        WHERE id = :id
                        """)
                        .setParameter("id", payload.finishedProductId)
                        .setParameter("qty", wastageQty.abs())
                        .executeUpdate();
            }
        }

        BigDecimal finishBalance = toDecimal(
                session.createNativeQuery("SELECT current_stock FROM products WHERE id = :id")
                        .setParameter("id", payload.finishedProductId)
                        .uniqueResult());

        if (producedQty.compareTo(BigDecimal.ZERO) != 0) {
            session.createNativeQuery("""
                    INSERT INTO stock_movements (product_id, movement_type, qty_in, qty_out, balance_after,
                                                 ref_type, ref_id, reason, created_by)
                    VALUES (:productId, :movementType, :qtyIn, :qtyOut, :balance,
                            'PRODUCTION', :refId, :reason, :userId)
                    """)
                    .setParameter("productId", payload.finishedProductId)
                    .setParameter("movementType", reverse ? "PRODUCTION_REVERSAL" : "PRODUCTION_OUTPUT")
                    .setParameter("qtyIn", producedQty.compareTo(BigDecimal.ZERO) > 0 ? producedQty : BigDecimal.ZERO)
                    .setParameter("qtyOut",
                            producedQty.compareTo(BigDecimal.ZERO) < 0 ? producedQty.abs() : BigDecimal.ZERO)
                    .setParameter("balance", finishBalance)
                    .setParameter("refId", productionId)
                    .setParameter("reason", reverse ? "Production reversal output deduction"
                            : "Production finished stock addition")
                    .setParameter("userId", userId)
                    .executeUpdate();
        }

        if (wastageQty.compareTo(BigDecimal.ZERO) != 0) {
            BigDecimal balanceAfterWastage = toDecimal(session
                    .createNativeQuery("SELECT current_stock FROM products WHERE id = :id")
                    .setParameter("id", payload.finishedProductId)
                    .uniqueResult());
            session.createNativeQuery("""
                    INSERT INTO stock_movements (product_id, movement_type, qty_in, qty_out, balance_after,
                                                 ref_type, ref_id, reason, created_by)
                    VALUES (:productId, :movementType, :qtyIn, :qtyOut, :balance,
                            'PRODUCTION', :refId, :reason, :userId)
                    """)
                    .setParameter("productId", payload.finishedProductId)
                    .setParameter("movementType", reverse ? "PRODUCTION_WASTAGE_REVERSAL" : "PRODUCTION_WASTAGE")
                    .setParameter("qtyIn",
                            wastageQty.compareTo(BigDecimal.ZERO) < 0 ? wastageQty.abs() : BigDecimal.ZERO)
                    .setParameter("qtyOut", wastageQty.compareTo(BigDecimal.ZERO) > 0 ? wastageQty : BigDecimal.ZERO)
                    .setParameter("balance", balanceAfterWastage)
                    .setParameter("refId", productionId)
                    .setParameter("reason", reverse ? "Wastage reversal" : "Wastage during production")
                    .setParameter("userId", userId)
                    .executeUpdate();
        }

        session.createNativeQuery("DELETE FROM wastage WHERE production_id = :id")
                .setParameter("id", productionId)
                .executeUpdate();
        if (!reverse && payload.wastageQty.compareTo(BigDecimal.ZERO) > 0) {
            session.createNativeQuery("""
                    INSERT INTO wastage (production_id, qty, wastage_type, reason, created_by)
                    VALUES (:productionId, :qty, :type, :reason, :createdBy)
                    """)
                    .setParameter("productionId", productionId)
                    .setParameter("qty", payload.wastageQty)
                    .setParameter("type", payload.wastageType.isBlank() ? null : payload.wastageType)
                    .setParameter("reason", payload.wastageReason.isBlank() ? null : payload.wastageReason)
                    .setParameter("createdBy", userId)
                    .executeUpdate();
        }
    }

    private void insertProductionItems(Session session, Long productionId, List<RawMaterialUsage> rawItems) {
        for (RawMaterialUsage item : rawItems) {
            session.createNativeQuery("""
                    INSERT INTO production_items
                    (production_id, raw_material_id, raw_material_code, raw_material_name,
                     available_stock, unit, qty_required, cost_per_unit, total_cost)
                    VALUES
                    (:productionId, :rawId, :rawCode, :rawName,
                     :availableStock, :unit, :qtyRequired, :costPerUnit, :totalCost)
                    """)
                    .setParameter("productionId", productionId)
                    .setParameter("rawId", item.productId)
                    .setParameter("rawCode", item.rawMaterialCode)
                    .setParameter("rawName", item.rawMaterialName)
                    .setParameter("availableStock", item.availableStock)
                    .setParameter("unit", item.unit)
                    .setParameter("qtyRequired", item.qtyRequired)
                    .setParameter("costPerUnit", item.costPerUnit)
                    .setParameter("totalCost", item.totalCost)
                    .executeUpdate();
        }
    }

    private List<RawMaterialUsage> loadProductionRawItems(Session session, Long productionId) {
        List<?> rows = session.createNativeQuery("""
                SELECT raw_material_id,
                       raw_material_code,
                       raw_material_name,
                       available_stock,
                       unit,
                       qty_required,
                       cost_per_unit,
                       total_cost
                FROM production_items
                WHERE production_id = :id
                ORDER BY id
                """)
                .setParameter("id", productionId)
                .list();

        List<RawMaterialUsage> items = new java.util.ArrayList<>();
        for (Object row : rows) {
            Object[] c = (Object[]) row;
            items.add(new RawMaterialUsage(
                    ((Number) c[0]).longValue(),
                    Objects.toString(c[1], ""),
                    Objects.toString(c[2], ""),
                    toDecimal(c[3]),
                    Objects.toString(c[4], "unit"),
                    toDecimal(c[5]),
                    toDecimal(c[6]),
                    toDecimal(c[7])));
        }
        return items;
    }

    private ProductionPayload parseProductionPayload(Session session, List<String> values, String key) {
        String productionNo = text(values, 0);
        if (productionNo.isBlank() || "AUTO".equalsIgnoreCase(productionNo)) {
            productionNo = generateProductionNo(session);
        }
        if (key != null && !key.isBlank()) {
            productionNo = key;
        }

        String batchNo = text(values, 1);
        if (batchNo.isBlank() || "AUTO".equalsIgnoreCase(batchNo)) {
            batchNo = generateProductionBatchNo(session);
        }

        LocalDateTime productionAt = parseDateTime(text(values, 2));
        String productionType = text(values, 3).isBlank() ? "Manufacturing" : text(values, 3);
        String status = text(values, 4).isBlank() ? "Draft" : text(values, 4);

        String finishedCode = text(values, 5);
        String finishedName = text(values, 6);
        String finishedBarcode = text(values, 7);
        String finishedCategory = text(values, 8);
        String finishedUnit = text(values, 9).isBlank() ? "unit" : text(values, 9);
        BigDecimal qtyProduced = decimal(text(values, 10));
        String sellingUnit = text(values, 11).isBlank() ? finishedUnit : text(values, 11);
        LocalDate packedDate = parseDate(text(values, 12));
        LocalDate expiryDate = parseDate(text(values, 13));
        String imagePath = text(values, 14);
        String notes = text(values, 15);
        String rawBlob = text(values, 16);
        BigDecimal packagingCost = decimal(text(values, 17));
        BigDecimal laborCost = decimal(text(values, 18));
        BigDecimal transportCost = decimal(text(values, 19));
        BigDecimal utilityCost = decimal(text(values, 20));
        BigDecimal otherCost = decimal(text(values, 21));
        BigDecimal wastageQty = decimal(text(values, 22));
        String wastageType = text(values, 23);
        String wastageReason = text(values, 24);
        String branchName = text(values, 25);
        Long approvedBy = userIdByUsername(session, text(values, 26));
        BigDecimal suggestedSellingPrice = decimal(text(values, 27));
        BigDecimal profitMarginPct = decimal(text(values, 28));
        BigDecimal rawCost = decimal(text(values, 29));
        BigDecimal totalCost = decimal(text(values, 30));
        String staffName = text(values, 31);

        Long finishedProductId = ensureFinishedProduct(session, finishedCode, finishedName, finishedBarcode,
                finishedCategory, finishedUnit, totalCost, qtyProduced, suggestedSellingPrice);
        String resolvedCode = productCodeById(session, finishedProductId);

        List<RawMaterialUsage> rawItems = parseRawMaterialBlob(session, rawBlob);
        if (rawCost.compareTo(BigDecimal.ZERO) <= 0) {
            rawCost = rawItems.stream().map(item -> item.totalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        if (totalCost.compareTo(BigDecimal.ZERO) <= 0) {
            totalCost = rawCost.add(packagingCost).add(laborCost).add(transportCost).add(utilityCost).add(otherCost);
        }
        BigDecimal costPerUnit = qtyProduced.compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.ZERO
                : totalCost.divide(qtyProduced, 4, RoundingMode.HALF_UP);

        return new ProductionPayload(
                productionNo,
                batchNo,
                productionAt,
                productionType,
                status,
                finishedProductId,
                resolvedCode,
                finishedName,
                finishedBarcode,
                finishedCategory,
                finishedUnit,
                sellingUnit,
                qtyProduced,
                packedDate,
                expiryDate,
                imagePath,
                notes,
                rawItems,
                packagingCost,
                laborCost,
                transportCost,
                utilityCost,
                otherCost,
                rawCost,
                totalCost,
                costPerUnit,
                suggestedSellingPrice,
                profitMarginPct,
                wastageQty,
                wastageType,
                wastageReason,
                branchName,
                approvedBy,
                staffName);
    }

    private void validateProductionPayload(Session session, ProductionPayload payload, Long editingId) {
        if (payload.finishedProductName.isBlank()) {
            throw new IllegalArgumentException("Finished product name is required.");
        }
        if (payload.qtyProduced.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Produced quantity must be greater than zero.");
        }
        if (payload.rawItems.isEmpty()) {
            throw new IllegalArgumentException("At least one raw material row is required.");
        }
        if (payload.wastageQty.compareTo(payload.qtyProduced) > 0) {
            throw new IllegalArgumentException("Wastage cannot exceed produced quantity.");
        }
        if (payload.expiryDate != null && payload.expiryDate.isBefore(payload.productionAt.toLocalDate())) {
            throw new IllegalArgumentException("Expiry date cannot be earlier than production date.");
        }

        String dupSql = editingId == null
                ? "SELECT COUNT(*) FROM production WHERE production_no = :no OR batch_no = :batch"
                : "SELECT COUNT(*) FROM production WHERE (production_no = :no OR batch_no = :batch) AND id <> :id";
        var dupQuery = session.createNativeQuery(dupSql)
                .setParameter("no", payload.productionNo)
                .setParameter("batch", payload.batchNo);
        if (editingId != null) {
            dupQuery.setParameter("id", editingId);
        }
        Number dup = (Number) dupQuery.uniqueResult();
        if (dup != null && dup.longValue() > 0L) {
            throw new IllegalArgumentException("Production ID or Batch Number already exists.");
        }

        for (RawMaterialUsage item : payload.rawItems) {
            if (item.qtyRequired.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Raw material quantity must be greater than zero.");
            }
            if (item.qtyRequired.compareTo(item.availableStock) > 0 && "COMPLETED".equalsIgnoreCase(payload.status)) {
                throw new IllegalArgumentException("Insufficient stock for raw material: " + item.rawMaterialCode);
            }
        }
    }

    private List<RawMaterialUsage> parseRawMaterialBlob(Session session, String blob) {
        List<RawMaterialUsage> items = new java.util.ArrayList<>();
        if (blob == null || blob.isBlank()) {
            return items;
        }

        for (String line : blob.split("\\n")) {
            if (line == null || line.isBlank()) {
                continue;
            }
            String[] p = line.split("\\|");
            String code = p.length > 0 ? p[0].trim() : "";
            if (code.isBlank()) {
                continue;
            }
            Long productId = productIdByCode(session, code);
            String name = p.length > 1 ? p[1].trim() : code;
            BigDecimal available = p.length > 2 ? decimal(p[2]) : BigDecimal.ZERO;
            String unit = p.length > 3 ? p[3].trim() : "unit";
            BigDecimal qty = p.length > 4 ? decimal(p[4]) : BigDecimal.ZERO;
            BigDecimal cpu = p.length > 5 ? decimal(p[5]) : BigDecimal.ZERO;
            items.add(new RawMaterialUsage(productId, code, name, available, unit, qty, cpu, qty.multiply(cpu)));
        }
        return items;
    }

    private Long ensureFinishedProduct(Session session, String code, String name, String barcode, String categoryName,
            String unit, BigDecimal totalCost, BigDecimal qtyProduced, BigDecimal sellingPrice) {
        String normalizedCode = code == null ? "" : code.trim();
        if (!normalizedCode.isBlank()) {
            Number existing = (Number) session.createNativeQuery("SELECT id FROM products WHERE product_code = :code")
                    .setParameter("code", normalizedCode)
                    .uniqueResult();
            if (existing != null) {
                return existing.longValue();
            }
        }

        Number byName = (Number) session
                .createNativeQuery("SELECT id FROM products WHERE LOWER(name)=LOWER(:name) LIMIT 1")
                .setParameter("name", name)
                .uniqueResult();
        if (byName != null) {
            return byName.longValue();
        }

        if (normalizedCode.isBlank()) {
            normalizedCode = generateNextProductCode(session);
        }
        String normalizedBarcode = barcode == null || barcode.isBlank() ? generateBarcode(session) : barcode.trim();
        assertBarcodeUnique(session, normalizedBarcode, normalizedCode);

        Long categoryId = null;
        String cat = categoryName == null ? "" : categoryName.trim();
        if (!cat.isBlank()) {
            Number cid = (Number) session.createNativeQuery("SELECT id FROM categories WHERE name = :name LIMIT 1")
                    .setParameter("name", cat)
                    .uniqueResult();
            if (cid == null) {
                session.createNativeQuery(
                        "INSERT INTO categories (name, description, status) VALUES (:name, 'Auto-created from production', 'ACTIVE')")
                        .setParameter("name", cat)
                        .executeUpdate();
                cid = (Number) session.createNativeQuery("SELECT id FROM categories WHERE name = :name LIMIT 1")
                        .setParameter("name", cat)
                        .uniqueResult();
            }
            categoryId = cid == null ? null : cid.longValue();
        }

        BigDecimal costPrice = qtyProduced.compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.ZERO
                : totalCost.divide(qtyProduced, 4, RoundingMode.HALF_UP);
        session.createNativeQuery("""
                INSERT INTO products
                (product_code, barcode, name, category_id, product_type, unit,
                 cost_price, selling_price, min_stock_level, current_stock, status)
                VALUES (:code, :barcode, :name, :categoryId, 'PACKED', :unit,
                        :costPrice, :sellingPrice, 0, 0, 'ACTIVE')
                """)
                .setParameter("code", normalizedCode)
                .setParameter("barcode", normalizedBarcode)
                .setParameter("name", name)
                .setParameter("categoryId", categoryId)
                .setParameter("unit", unit == null || unit.isBlank() ? "unit" : unit)
                .setParameter("costPrice", costPrice)
                .setParameter("sellingPrice", sellingPrice.compareTo(BigDecimal.ZERO) <= 0 ? costPrice : sellingPrice)
                .executeUpdate();

        return productIdByCode(session, normalizedCode);
    }

    private String productCodeById(Session session, Long productId) {
        Object value = session.createNativeQuery("SELECT product_code FROM products WHERE id = :id")
                .setParameter("id", productId)
                .uniqueResult();
        return Objects.toString(value, "");
    }

    private LocalDateTime parseDateTime(String text) {
        if (text == null || text.isBlank()) {
            return LocalDateTime.now().withSecond(0).withNano(0);
        }
        String value = text.trim();
        if (value.length() == 10) {
            return LocalDate.parse(value).atStartOfDay();
        }
        if (value.contains(" ")) {
            value = value.replace(" ", "T");
        }
        return LocalDateTime.parse(value);
    }

    private LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return LocalDate.parse(text.trim());
    }

    private BigDecimal decimal(String text) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(text.trim());
    }

    private String text(List<String> values, int index) {
        if (values == null || index < 0 || index >= values.size()) {
            return "";
        }
        return values.get(index) == null ? "" : values.get(index).trim();
    }

    private boolean isPrivilegedUser(Session session, Long userId) {
        Object role = session.createNativeQuery("""
                SELECT r.name
                FROM users u
                JOIN roles r ON r.id = u.role_id
                WHERE u.id = :userId
                """)
                .setParameter("userId", userId)
                .uniqueResult();
        String roleName = Objects.toString(role, "");
        return "ADMIN".equalsIgnoreCase(roleName) || "SYSTEM_ADMINISTRATOR".equalsIgnoreCase(roleName)
                || "MANAGER".equalsIgnoreCase(roleName);
    }

    private String generateProductionNo(Session session) {
        Number nextAutoIncrement = (Number) session.createNativeQuery("""
                SELECT COALESCE(AUTO_INCREMENT, 1)
                FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'production'
                """)
                .uniqueResult();
        long next = nextAutoIncrement == null ? 1L : nextAutoIncrement.longValue();
        return "PROD" + String.format("%05d", next);
    }

    private String generateProductionBatchNo(Session session) {
        Number nextAutoIncrement = (Number) session.createNativeQuery("""
                SELECT COALESCE(AUTO_INCREMENT, 1)
                FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'production'
                """)
                .uniqueResult();
        long next = nextAutoIncrement == null ? 1L : nextAutoIncrement.longValue();
        return "BATCH" + LocalDate.now().toString().replace("-", "") + "-" + String.format("%04d", next);
    }

    private Long userIdByUsername(Session session, String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        Number id = (Number) session.createNativeQuery("SELECT id FROM users WHERE LOWER(username) = LOWER(:u) LIMIT 1")
                .setParameter("u", username.trim())
                .uniqueResult();
        return id == null ? null : id.longValue();
    }

    private static final class RawMaterialUsage {
        private final Long productId;
        private final String rawMaterialCode;
        private final String rawMaterialName;
        private final BigDecimal availableStock;
        private final String unit;
        private final BigDecimal qtyRequired;
        private final BigDecimal costPerUnit;
        private final BigDecimal totalCost;

        private RawMaterialUsage(Long productId, String rawMaterialCode, String rawMaterialName,
                BigDecimal availableStock, String unit, BigDecimal qtyRequired,
                BigDecimal costPerUnit, BigDecimal totalCost) {
            this.productId = productId;
            this.rawMaterialCode = rawMaterialCode;
            this.rawMaterialName = rawMaterialName;
            this.availableStock = availableStock;
            this.unit = unit;
            this.qtyRequired = qtyRequired;
            this.costPerUnit = costPerUnit;
            this.totalCost = totalCost;
        }
    }

    private static final class ProductionPayload {
        private final String productionNo;
        private final String batchNo;
        private final LocalDateTime productionAt;
        private final String productionType;
        private final String status;
        private final Long finishedProductId;
        private final String finishedProductCode;
        private final String finishedProductName;
        private final String finishedBarcode;
        private final String finishedCategory;
        private final String finishedUnit;
        private final String sellingUnit;
        private final BigDecimal qtyProduced;
        private final LocalDate packedDate;
        private final LocalDate expiryDate;
        private final String imagePath;
        private final String notes;
        private final List<RawMaterialUsage> rawItems;
        private final BigDecimal packagingCost;
        private final BigDecimal laborCost;
        private final BigDecimal transportCost;
        private final BigDecimal utilityCost;
        private final BigDecimal otherCost;
        private final BigDecimal rawMaterialCost;
        private final BigDecimal totalProductionCost;
        private final BigDecimal costPerUnit;
        private final BigDecimal suggestedSellingPrice;
        private final BigDecimal profitMarginPct;
        private final BigDecimal wastageQty;
        private final String wastageType;
        private final String wastageReason;
        private final String branchName;
        private final Long approvedBy;
        private final String staffName;

        private ProductionPayload(String productionNo, String batchNo, LocalDateTime productionAt,
                String productionType, String status, Long finishedProductId, String finishedProductCode,
                String finishedProductName, String finishedBarcode, String finishedCategory,
                String finishedUnit, String sellingUnit, BigDecimal qtyProduced, LocalDate packedDate,
                LocalDate expiryDate, String imagePath, String notes, List<RawMaterialUsage> rawItems,
                BigDecimal packagingCost, BigDecimal laborCost, BigDecimal transportCost,
                BigDecimal utilityCost, BigDecimal otherCost, BigDecimal rawMaterialCost,
                BigDecimal totalProductionCost, BigDecimal costPerUnit, BigDecimal suggestedSellingPrice,
                BigDecimal profitMarginPct, BigDecimal wastageQty, String wastageType,
                String wastageReason, String branchName, Long approvedBy, String staffName) {
            this.productionNo = productionNo;
            this.batchNo = batchNo;
            this.productionAt = productionAt;
            this.productionType = productionType;
            this.status = status;
            this.finishedProductId = finishedProductId;
            this.finishedProductCode = finishedProductCode;
            this.finishedProductName = finishedProductName;
            this.finishedBarcode = finishedBarcode;
            this.finishedCategory = finishedCategory;
            this.finishedUnit = finishedUnit;
            this.sellingUnit = sellingUnit;
            this.qtyProduced = qtyProduced;
            this.packedDate = packedDate;
            this.expiryDate = expiryDate;
            this.imagePath = imagePath;
            this.notes = notes;
            this.rawItems = rawItems;
            this.packagingCost = packagingCost;
            this.laborCost = laborCost;
            this.transportCost = transportCost;
            this.utilityCost = utilityCost;
            this.otherCost = otherCost;
            this.rawMaterialCost = rawMaterialCost;
            this.totalProductionCost = totalProductionCost;
            this.costPerUnit = costPerUnit;
            this.suggestedSellingPrice = suggestedSellingPrice;
            this.profitMarginPct = profitMarginPct;
            this.wastageQty = wastageQty;
            this.wastageType = wastageType;
            this.wastageReason = wastageReason;
            this.branchName = branchName;
            this.approvedBy = approvedBy;
            this.staffName = staffName;
        }
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(value.toString());
    }

    private BigDecimal computeExpectedCash(Session session, Long userId, BigDecimal opening) {
        BigDecimal safeOpening = opening == null ? BigDecimal.ZERO : opening;
        BigDecimal sales = toDecimal(session.createNativeQuery("""
                SELECT COALESCE(SUM(grand_total), 0)
                FROM sales
                WHERE created_by = :userId
                  AND DATE(sale_date) = CURDATE()
                  AND COALESCE(payment_status, 'PAID') NOT IN ('REFUNDED', 'CANCELLED')
                """)
                .setParameter("userId", userId)
                .uniqueResult());

        BigDecimal refunds = toDecimal(session.createNativeQuery("""
                SELECT COALESCE(SUM(grand_total), 0)
                FROM sales
                WHERE created_by = :userId
                  AND DATE(sale_date) = CURDATE()
                  AND COALESCE(payment_status, '') = 'REFUNDED'
                """)
                .setParameter("userId", userId)
                .uniqueResult());

        return safeOpening.add(sales).subtract(refunds).setScale(2, RoundingMode.HALF_UP);
    }

    private void assertPermissionByCode(Session session, Long userId, String code) {
        String roleName = (String) session.createNativeQuery("""
                SELECT r.name
                FROM users u
                JOIN roles r ON r.id = u.role_id
                WHERE u.id = :userId
                """)
                .setParameter("userId", userId)
                .uniqueResult();

        if ("ADMIN".equalsIgnoreCase(roleName) || "SYSTEM_ADMINISTRATOR".equalsIgnoreCase(roleName)) {
            return;
        }

        Number denyCount = (Number) session.createNativeQuery("""
                SELECT COUNT(*)
                FROM user_permissions up
                JOIN permissions p ON p.id = up.permission_id
                WHERE up.user_id = :userId
                  AND p.code = :code
                  AND up.is_allowed = 0
                """)
                .setParameter("userId", userId)
                .setParameter("code", code)
                .uniqueResult();
        if (denyCount != null && denyCount.longValue() > 0L) {
            throw new IllegalStateException("Permission denied: " + code);
        }

        Number roleAllow = (Number) session.createNativeQuery("""
                SELECT COUNT(*)
                FROM users u
                JOIN role_permissions rp ON rp.role_id = u.role_id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE u.id = :userId
                  AND p.code = :code
                """)
                .setParameter("userId", userId)
                .setParameter("code", code)
                .uniqueResult();

        Number userAllow = (Number) session.createNativeQuery("""
                SELECT COUNT(*)
                FROM user_permissions up
                JOIN permissions p ON p.id = up.permission_id
                WHERE up.user_id = :userId
                  AND p.code = :code
                  AND up.is_allowed = 1
                """)
                .setParameter("userId", userId)
                .setParameter("code", code)
                .uniqueResult();

        if ((roleAllow == null || roleAllow.longValue() == 0L)
                && (userAllow == null || userAllow.longValue() == 0L)) {
            throw new IllegalStateException("Permission denied: " + code);
        }
    }

    private void assertCashierRole(Session session, Long userId) {
        String roleName = (String) session.createNativeQuery("""
                SELECT r.name
                FROM users u
                JOIN roles r ON r.id = u.role_id
                WHERE u.id = :userId
                """)
                .setParameter("userId", userId)
                .uniqueResult();

        if (!"CASHIER".equalsIgnoreCase(Objects.toString(roleName, ""))) {
            throw new IllegalStateException("Petty cash requests are allowed only for cashier users.");
        }
    }

    private void requirePermissionFor(Session session, Long userId, ModuleId moduleId, String action) {
        String code = permissionCodeFor(moduleId, action);
        if (code == null || userId == null) {
            return;
        }

        String roleName = (String) session.createNativeQuery("""
                SELECT r.name
                FROM users u
                JOIN roles r ON r.id = u.role_id
                WHERE u.id = :userId
                """)
                .setParameter("userId", userId)
                .uniqueResult();
        if ("ADMIN".equalsIgnoreCase(roleName) || "SYSTEM_ADMINISTRATOR".equalsIgnoreCase(roleName)) {
            return;
        }

        Number denyCount = (Number) session.createNativeQuery("""
                SELECT COUNT(*)
                FROM user_permissions up
                JOIN permissions p ON p.id = up.permission_id
                WHERE up.user_id = :userId
                  AND p.code = :code
                  AND up.is_allowed = 0
                """)
                .setParameter("userId", userId)
                .setParameter("code", code)
                .uniqueResult();
        if (denyCount != null && denyCount.longValue() > 0) {
            throw new IllegalStateException("Permission denied: " + code);
        }

        Number allowCount = (Number) session.createNativeQuery("""
                SELECT COUNT(*)
                FROM users u
                JOIN role_permissions rp ON rp.role_id = u.role_id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE u.id = :userId
                  AND p.code = :code
                """)
                .setParameter("userId", userId)
                .setParameter("code", code)
                .uniqueResult();

        Number allowOverride = (Number) session.createNativeQuery("""
                SELECT COUNT(*)
                FROM user_permissions up
                JOIN permissions p ON p.id = up.permission_id
                WHERE up.user_id = :userId
                  AND p.code = :code
                  AND up.is_allowed = 1
                """)
                .setParameter("userId", userId)
                .setParameter("code", code)
                .uniqueResult();

        if ((allowCount == null || allowCount.longValue() == 0L)
                && (allowOverride == null || allowOverride.longValue() == 0L)) {
            throw new IllegalStateException("Permission denied: " + code);
        }
    }

    private String permissionCodeFor(ModuleId moduleId, String action) {
        return switch (moduleId) {
            case USERS -> "users:" + action;
            case PRODUCTS -> "products:" + action;
            case CATEGORIES -> "categories:" + action;
            case SUPPLIERS -> "suppliers:" + action;
            case CUSTOMERS -> "customers:" + action;
            case PRODUCTION -> "production:" + action;
            case CONVERSION_RULES -> "conversion_rules:" + action;
            default -> null;
        };
    }
}
