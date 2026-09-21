package com.smartpos.presentation.modules;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class InMemoryModuleStore {
    private final AtomicLong saleCounter = new AtomicLong(1);
    private final AtomicLong purchaseCounter = new AtomicLong(1);
    private final AtomicLong conversionRuleCounter = new AtomicLong(2);
    private final AtomicLong userCounter = new AtomicLong(2);

    private final List<List<String>> products = new ArrayList<>();
    private final List<List<String>> categories = new ArrayList<>();
    private final List<List<String>> suppliers = new ArrayList<>();
    private final List<List<String>> customers = new ArrayList<>();
    private final List<List<String>> purchases = new ArrayList<>();
    private final List<List<String>> productions = new ArrayList<>();
    private final List<List<String>> conversions = new ArrayList<>();
    private final List<List<String>> conversionRules = new ArrayList<>();
    private final List<List<String>> sales = new ArrayList<>();
    private final List<List<String>> users = new ArrayList<>();
    private final Map<String, String> settings = new LinkedHashMap<>();
    private long nextProductSequence;
    private static final Pattern PRODUCT_CODE_PATTERN = Pattern.compile("^PRD(\\d+)$");

    public InMemoryModuleStore() {
        products.add(new ArrayList<>(List.of("SUG-BULK-100", "Sugar Bulk 100kg", "BULK", "100", "1.50")));
        products.add(new ArrayList<>(List.of("SUG-PACK-1", "Sugar Packet 1kg", "PACKED", "20", "2.10")));
        categories.add(new ArrayList<>(List.of("Sugar", "Sugar products", "ACTIVE")));
        suppliers.add(
                new ArrayList<>(List.of("SUP-001", "Main Supplier", "+000000001", "supplier@demo.local", "ACTIVE")));
        customers.add(new ArrayList<>(List.of("CUS-001", "Walk-in", "", "", "ACTIVE")));
        conversionRules.add(new ArrayList<>(List.of("1", "SUG-BULK-100", "SUG-PACK-1", "1.0", "ACTIVE", "")));
        users.add(new ArrayList<>(List.of("1", "admin", "System Administrator", "admin@smartpos.local", "ADMIN",
                "ACTIVE", "", "", "")));
        settings.put("company.name", "SmartPOS Demo Store");
        settings.put("currency.code", "USD");
        settings.put("currency.symbol", "$");
        settings.put("tax.rate", "0.00");
        settings.put("receipt.footer", "Thank you, come again!");
        settings.put("session.timeout.minutes", "30");
        nextProductSequence = initializeNextProductSequence();
    }

    public synchronized String peekNextProductCode() {
        return "PRD" + String.format("%04d", nextProductSequence);
    }

    public synchronized String claimNextProductCode() {
        String code = peekNextProductCode();
        nextProductSequence++;
        return code;
    }

    private long initializeNextProductSequence() {
        long max = 0L;
        for (List<String> row : products) {
            if (row.isEmpty()) {
                continue;
            }
            Matcher matcher = PRODUCT_CODE_PATTERN.matcher(row.get(0));
            if (matcher.matches()) {
                long value = Long.parseLong(matcher.group(1));
                if (value > max) {
                    max = value;
                }
            }
        }
        return max + 1L;
    }

    public Map<String, String> settings() {
        return new LinkedHashMap<>(settings);
    }

    public void saveSettings(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String> entry : values.entrySet()) {
            settings.put(entry.getKey(), entry.getValue() == null ? "" : entry.getValue().trim());
        }
    }

    public List<List<String>> rows(ModuleId moduleId) {
        return switch (moduleId) {
            case PRODUCTS -> copy(products);
            case CATEGORIES -> copy(categories);
            case SUPPLIERS -> copy(suppliers);
            case CUSTOMERS -> copy(customers);
            case PURCHASES -> copy(purchases);
            case PRODUCTION -> copy(productions);
            case CONVERSIONS -> copy(conversions);
            case CONVERSION_RULES -> copy(conversionRules);
            case SALES -> copy(sales);
            case STOCK -> copy(products);
            case USERS -> copy(users);
            case POS -> posRows();
            default -> List.of();
        };
    }

    public void upsert(ModuleId moduleId, String key, List<String> row) {
        List<List<String>> list = mutable(moduleId);
        if (moduleId == ModuleId.PRODUCTS) {
            int idx = indexOf(list, key);
            if (idx >= 0) {
                List<String> current = new ArrayList<>(list.get(idx));
                BigDecimal nextStock = new BigDecimal(current.get(3)).add(new BigDecimal(row.get(3)));
                current.set(1, row.get(1));
                current.set(2, row.get(2));
                current.set(3, nextStock.toPlainString());
                current.set(4, row.get(4));
                list.set(idx, current);
                return;
            }
        }
        if (moduleId == ModuleId.CONVERSION_RULES && row.size() >= 4) {
            List<String> normalized = new ArrayList<>();
            int idx = indexOf(list, key);
            String id = idx >= 0 ? list.get(idx).get(0) : String.valueOf(conversionRuleCounter.getAndIncrement());
            normalized.add(id);
            normalized.add(row.get(0));
            normalized.add(row.get(1));
            normalized.add(row.get(2));
            normalized.add(row.get(3));
            normalized.add(row.size() > 4 ? row.get(4) : "");
            row = normalized;
        }
        if (moduleId == ModuleId.USERS && row.size() >= 7) {
            List<String> normalized = new ArrayList<>();
            int idx = indexOf(list, key);
            String id = idx >= 0 ? list.get(idx).get(0) : String.valueOf(userCounter.getAndIncrement());
            normalized.add(id);
            normalized.add(row.get(1));
            normalized.add(row.get(0));
            normalized.add(row.size() > 2 ? row.get(2) : "");
            normalized.add(row.size() > 5 ? row.get(5) : "CUSTOM");
            normalized.add(row.size() > 6 ? row.get(6) : "ACTIVE");
            normalized.add("");
            normalized.add(row.size() > 7 ? row.get(7) : "");
            normalized.add(row.size() > 8 ? row.get(8) : "");
            row = normalized;
            key = id;
        }
        int idx = indexOf(list, key);
        if (idx >= 0) {
            list.set(idx, new ArrayList<>(row));
        } else {
            list.add(new ArrayList<>(row));
        }
    }

    public void delete(ModuleId moduleId, String key) {
        List<List<String>> list = mutable(moduleId);
        int idx = indexOf(list, key);
        if (idx >= 0) {
            list.remove(idx);
        }
    }

    public void addPurchase(String supplierCode, String productCode, BigDecimal quantity, BigDecimal unitCost) {
        String purchaseNo = "PO-" + purchaseCounter.getAndIncrement();
        BigDecimal total = quantity.multiply(unitCost);
        purchases.add(new ArrayList<>(List.of(
                purchaseNo,
                supplierCode,
                java.time.LocalDateTime.now().toString(),
                total.toPlainString())));
        adjustStock(productCode, quantity);
    }

    public void addSale(String productCode, BigDecimal quantity) {
        String invoiceNo = "INV-" + saleCounter.getAndIncrement();
        BigDecimal price = priceOf(productCode);
        BigDecimal total = quantity.multiply(price);
        sales.add(new ArrayList<>(List.of(
                invoiceNo,
                java.time.LocalDateTime.now().toString(),
                "Walk-in",
                total.toPlainString(),
                "PAID")));
        adjustStock(productCode, quantity.negate());
    }

    public void addConversion(String targetCode, BigDecimal targetQty) {
        List<String> activeRule = null;
        for (List<String> rule : conversionRules) {
            if (rule.get(2).equalsIgnoreCase(targetCode) && "ACTIVE".equalsIgnoreCase(rule.get(4))) {
                activeRule = rule;
                break;
            }
        }

        if (activeRule == null) {
            throw new IllegalStateException("No active conversion rule found for product: " + targetCode);
        }

        String sourceCode = activeRule.get(1);
        BigDecimal ratio = new BigDecimal(activeRule.get(3));
        BigDecimal sourceDeduct = targetQty.multiply(ratio);
        adjustStock(sourceCode, sourceDeduct.negate());
        adjustStock(targetCode, targetQty);
        conversions.add(new ArrayList<>(List.of(
                "CNV-" + System.currentTimeMillis(),
                java.time.LocalDateTime.now().toString(),
                sourceCode,
                targetCode,
                sourceDeduct.toPlainString(),
                targetQty.toPlainString(),
                "system")));
    }

    public void adjustStock(String productCode, BigDecimal quantity, boolean increase, String reason) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Adjustment quantity must be greater than zero.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Adjustment reason is required.");
        }
        adjustStock(productCode, increase ? quantity : quantity.negate());
    }

    public List<ProductLookup> searchProducts(String query, int limit) {
        String term = query == null ? "" : query.trim().toLowerCase();
        List<ProductLookup> result = new ArrayList<>();
        for (List<String> p : products) {
            String code = p.get(0);
            String name = p.get(1);
            String type = p.get(2);
            if (!term.isBlank()
                    && !code.toLowerCase().contains(term)
                    && !name.toLowerCase().contains(term)
                    && !type.toLowerCase().contains(term)) {
                continue;
            }
            result.add(new ProductLookup(
                    (long) result.size() + 1,
                    code,
                    "",
                    name,
                    type,
                    type,
                    "unit",
                    new BigDecimal(p.get(4)),
                    new BigDecimal(p.get(3))));
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    public CheckoutResult checkout(BillingCart cart, String paymentMethod, Long customerId, Long userId,
            BigDecimal discountTotal) {
        String invoiceNo = "INV-" + saleCounter.getAndIncrement();
        BigDecimal subtotal = cart.subtotal();
        BigDecimal discount = discountTotal == null ? BigDecimal.ZERO : discountTotal;
        BigDecimal grandTotal = subtotal.subtract(discount).max(BigDecimal.ZERO);

        sales.add(new ArrayList<>(List.of(
                invoiceNo,
                java.time.LocalDateTime.now().toString(),
                customerId == null ? "Walk-in" : customerId.toString(),
                grandTotal.toPlainString(),
                "PAID")));

        for (BillingCart.BillingCartItem item : cart.items()) {
            adjustStock(item.productCode(), item.quantity().negate());
        }

        return new CheckoutResult(1L, invoiceNo, subtotal, discount, BigDecimal.ZERO.setScale(2), grandTotal);
    }

    private BigDecimal priceOf(String productCode) {
        for (List<String> p : products) {
            if (p.get(0).equalsIgnoreCase(productCode)) {
                return new BigDecimal(p.get(4));
            }
        }
        return BigDecimal.ZERO;
    }

    private void adjustStock(String productCode, BigDecimal delta) {
        for (List<String> p : products) {
            if (p.get(0).equalsIgnoreCase(productCode)) {
                BigDecimal current = new BigDecimal(p.get(3));
                BigDecimal next = current.add(delta);
                if (next.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalStateException("Insufficient stock for product " + productCode);
                }
                p.set(3, next.toPlainString());
                return;
            }
        }
        throw new IllegalStateException("Product not found: " + productCode);
    }

    private List<List<String>> posRows() {
        List<List<String>> rows = new ArrayList<>();
        for (List<String> p : products) {
            rows.add(List.of(p.get(1), p.get(3), p.get(4), p.get(0), ""));
        }
        return rows;
    }

    private List<List<String>> mutable(ModuleId moduleId) {
        return switch (moduleId) {
            case PRODUCTS -> products;
            case CATEGORIES -> categories;
            case SUPPLIERS -> suppliers;
            case CUSTOMERS -> customers;
            case CONVERSION_RULES -> conversionRules;
            case PRODUCTION -> productions;
            case USERS -> users;
            default -> throw new IllegalArgumentException("Unsupported module for CRUD: " + moduleId);
        };
    }

    private int indexOf(List<List<String>> list, String key) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).get(0).equalsIgnoreCase(key)) {
                return i;
            }
        }
        return -1;
    }

    private List<List<String>> copy(List<List<String>> rows) {
        List<List<String>> copied = new ArrayList<>();
        for (List<String> row : rows) {
            copied.add(new ArrayList<>(row));
        }
        return copied;
    }
}
