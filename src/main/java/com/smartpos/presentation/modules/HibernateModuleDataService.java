package com.smartpos.presentation.modules;

import com.smartpos.infrastructure.persistence.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.query.NativeQuery;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@SuppressWarnings("deprecation")
public class HibernateModuleDataService implements ModuleDataService {
        private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

        @Override
        public DashboardMetrics dashboardMetrics() {
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        BigDecimal today = toDecimal(session.createNativeQuery("""
                                        SELECT COALESCE(SUM(grand_total), 0)
                                        FROM sales
                                        WHERE DATE(sale_date) = CURDATE()
                                        """).uniqueResult());

                        BigDecimal week = toDecimal(session.createNativeQuery("""
                                        SELECT COALESCE(SUM(grand_total), 0)
                                        FROM sales
                                        WHERE YEARWEEK(sale_date, 1) = YEARWEEK(CURDATE(), 1)
                                        """).uniqueResult());

                        Number lowStock = (Number) session
                                        .createNativeQuery(
                                                        """
                                                                        SELECT COUNT(*)
                                                                        FROM products
                                                                                                                                                                                                WHERE status = 'ACTIVE'
                                                                                                                                                                                                        AND COALESCE(min_stock_level, 0) > 0
                                                                                                                                                                                                        AND COALESCE(current_stock, 0) > 0
                                                                                                                                                                                                        AND COALESCE(current_stock, 0) <= COALESCE(min_stock_level, 0)
                                                                        """)
                                        .uniqueResult();

                        Number activeProducts = (Number) session.createNativeQuery("""
                                        SELECT COUNT(*)
                                        FROM products
                                        WHERE status = 'ACTIVE'
                                        """).uniqueResult();

                        return new DashboardMetrics(
                                        "$" + MONEY.format(today),
                                        "$" + MONEY.format(week),
                                        String.valueOf(lowStock == null ? 0 : lowStock.longValue()),
                                        String.valueOf(activeProducts == null ? 0 : activeProducts.longValue()));
                }
        }

        @Override
        public List<List<String>> dashboardDailySales(int days) {
                int safeDays = Math.max(1, Math.min(days, 31));
                DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);
                Map<LocalDate, BigDecimal> byDay = new LinkedHashMap<>();

                LocalDate today = LocalDate.now();
                LocalDate fromDate = today.minusDays(safeDays - 1L);
                for (int i = 0; i < safeDays; i++) {
                        LocalDate day = fromDate.plusDays(i);
                        byDay.put(day, BigDecimal.ZERO);
                }

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery("""
                                        SELECT DATE(s.sale_date), COALESCE(SUM(s.grand_total), 0)
                                        FROM sales s
                                        WHERE s.sale_date >= :fromDate
                                        GROUP BY DATE(s.sale_date)
                                        ORDER BY DATE(s.sale_date)
                                        """)
                                        .setParameter("fromDate", LocalDateTime.of(fromDate, LocalTime.MIN))
                                        .list();

                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                LocalDate day = toLocalDate(cols[0]);
                                if (day != null && byDay.containsKey(day)) {
                                        byDay.put(day, toDecimal(cols[1]));
                                }
                        }
                }

                List<List<String>> result = new ArrayList<>();
                for (Map.Entry<LocalDate, BigDecimal> entry : byDay.entrySet()) {
                        result.add(List.of(entry.getKey().format(labelFmt), entry.getValue().toPlainString()));
                }
                return result;
        }

        @Override
        public List<List<String>> dashboardMonthlyIncomeVsExpense(int months) {
                int safeMonths = Math.max(1, Math.min(months, 24));
                DateTimeFormatter monthLabelFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
                Map<YearMonth, BigDecimal> income = new LinkedHashMap<>();
                Map<YearMonth, BigDecimal> expense = new LinkedHashMap<>();

                YearMonth current = YearMonth.now();
                YearMonth start = current.minusMonths(safeMonths - 1L);
                LocalDate fromDate = start.atDay(1);

                for (int i = 0; i < safeMonths; i++) {
                        YearMonth month = start.plusMonths(i);
                        income.put(month, BigDecimal.ZERO);
                        expense.put(month, BigDecimal.ZERO);
                }

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> incomeRows = session.createNativeQuery("""
                                        SELECT YEAR(s.sale_date), MONTH(s.sale_date), COALESCE(SUM(s.grand_total), 0)
                                        FROM sales s
                                        WHERE s.sale_date >= :fromDate
                                        GROUP BY YEAR(s.sale_date), MONTH(s.sale_date)
                                        """)
                                        .setParameter("fromDate", LocalDateTime.of(fromDate, LocalTime.MIN))
                                        .list();

                        for (Object row : incomeRows) {
                                Object[] cols = (Object[]) row;
                                YearMonth ym = toYearMonth(cols[0], cols[1]);
                                if (ym != null && income.containsKey(ym)) {
                                        income.put(ym, toDecimal(cols[2]));
                                }
                        }

                        List<?> expenseRows = session
                                        .createNativeQuery(
                                                        """
                                                                        SELECT YEAR(p.purchase_date), MONTH(p.purchase_date), COALESCE(SUM(p.grand_total), 0)
                                                                        FROM purchases p
                                                                        WHERE p.purchase_date >= :fromDate
                                                                        GROUP BY YEAR(p.purchase_date), MONTH(p.purchase_date)
                                                                        """)
                                        .setParameter("fromDate", LocalDateTime.of(fromDate, LocalTime.MIN))
                                        .list();

                        for (Object row : expenseRows) {
                                Object[] cols = (Object[]) row;
                                YearMonth ym = toYearMonth(cols[0], cols[1]);
                                if (ym != null && expense.containsKey(ym)) {
                                        expense.put(ym, toDecimal(cols[2]));
                                }
                        }
                }

                List<List<String>> result = new ArrayList<>();
                for (YearMonth month : income.keySet()) {
                        result.add(List.of(
                                        month.atDay(1).format(monthLabelFmt),
                                        income.getOrDefault(month, BigDecimal.ZERO).toPlainString(),
                                        expense.getOrDefault(month, BigDecimal.ZERO).toPlainString()));
                }
                return result;
        }

        @Override
        public List<List<String>> dashboardTopProducts(int limit) {
                int safeLimit = Math.max(1, Math.min(limit, 20));
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery("""
                                        SELECT p.product_code,
                                               p.name,
                                               COALESCE(c.name, 'Uncategorized'),
                                               COALESCE(SUM(si.line_total), 0)
                                        FROM sale_items si
                                        JOIN products p ON p.id = si.product_id
                                        LEFT JOIN categories c ON c.id = p.category_id
                                        GROUP BY p.id, p.product_code, p.name, c.name
                                        ORDER BY SUM(si.line_total) DESC
                                        LIMIT :limit
                                        """)
                                        .setParameter("limit", safeLimit)
                                        .list();

                        List<List<String>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(List.of(
                                                Objects.toString(cols[0], ""),
                                                Objects.toString(cols[1], ""),
                                                Objects.toString(cols[2], "Uncategorized"),
                                                toDecimal(cols[3]).toPlainString()));
                        }
                        return result;
                }
        }

        @Override
        public List<List<String>> dashboardSalesByCategory(int limit) {
                int safeLimit = Math.max(1, Math.min(limit, 12));
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery("""
                                        SELECT COALESCE(c.name, 'Uncategorized'),
                                               COALESCE(SUM(si.line_total), 0)
                                        FROM sale_items si
                                        JOIN products p ON p.id = si.product_id
                                        LEFT JOIN categories c ON c.id = p.category_id
                                        GROUP BY c.name
                                        ORDER BY SUM(si.line_total) DESC
                                        LIMIT :limit
                                        """)
                                        .setParameter("limit", safeLimit)
                                        .list();

                        List<List<String>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(List.of(Objects.toString(cols[0], "Uncategorized"),
                                                toDecimal(cols[1]).toPlainString()));
                        }
                        return result;
                }
        }

        @Override
        public List<List<String>> dashboardPurchasesBySupplier(int limit) {
                int safeLimit = Math.max(1, Math.min(limit, 12));
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery("""
                                        SELECT s.name,
                                               COALESCE(SUM(p.grand_total), 0)
                                        FROM purchases p
                                        JOIN suppliers s ON s.id = p.supplier_id
                                        GROUP BY s.id, s.name
                                        ORDER BY SUM(p.grand_total) DESC
                                        LIMIT :limit
                                        """)
                                        .setParameter("limit", safeLimit)
                                        .list();

                        List<List<String>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(List.of(Objects.toString(cols[0], ""), toDecimal(cols[1]).toPlainString()));
                        }
                        return result;
                }
        }

        @Override
        public List<List<String>> rowsFor(ModuleId moduleId, int limit) {
                String sql = switch (moduleId) {
                        case SALES ->
                                """
                                                SELECT s.invoice_no, DATE_FORMAT(s.sale_date, '%Y-%m-%d %H:%i'),
                                                       COALESCE(c.name, 'Walk-in'), CAST(s.grand_total AS CHAR), s.payment_status
                                                FROM sales s
                                                LEFT JOIN customers c ON c.id = s.customer_id
                                                ORDER BY s.sale_date DESC
                                                LIMIT :limit
                                                """;
                        case PRODUCTS ->
                                """
                                                      SELECT p.product_code,
                                                              p.name,
                                                              COALESCE(p.barcode, ''),
                                                              COALESCE(c.name, ''),
                                                              p.product_type,
                                                              p.unit,
                                                              CAST(p.selling_price AS CHAR),
                                                              CAST(p.cost_price AS CHAR),
                                                              CAST(p.current_stock AS CHAR),
                                                              CAST(p.min_stock_level AS CHAR),
                                                              p.status
                                                        FROM products p
                                                      LEFT JOIN categories c ON c.id = p.category_id
                                                ORDER BY name
                                                LIMIT :limit
                                                """;
                        case CATEGORIES ->
                                """
                                                SELECT c.name, COALESCE(c.description, ''), CAST(COALESCE(COUNT(p.id), 0) AS CHAR), c.status
                                                FROM categories c
                                                LEFT JOIN products p ON p.category_id = c.id AND p.status = 'ACTIVE'
                                                GROUP BY c.id, c.name, c.description, c.status
                                                ORDER BY c.name
                                                LIMIT :limit
                                                """;
                        case SUPPLIERS -> """
                                        SELECT s.supplier_code,
                                               s.name,
                                               COALESCE(s.phone, ''),
                                               COALESCE(s.email, ''),
                                               CAST(COALESCE(SUM(p.grand_total), 0) AS CHAR),
                                               s.status
                                        FROM suppliers s
                                        LEFT JOIN purchases p ON p.supplier_id = s.id
                                        GROUP BY s.id
                                        ORDER BY s.name
                                        LIMIT :limit
                                        """;
                        case PURCHASES ->
                                """
                                                SELECT p.purchase_no, s.name, DATE_FORMAT(p.purchase_date, '%Y-%m-%d %H:%i'), CAST(p.grand_total AS CHAR)
                                                FROM purchases p
                                                JOIN suppliers s ON s.id = p.supplier_id
                                                ORDER BY p.purchase_date DESC
                                                LIMIT :limit
                                                """;
                        case STOCK ->
                                """
                                                SELECT product_code, name, product_type, CAST(current_stock AS CHAR), CAST(selling_price AS CHAR)
                                                FROM products
                                                WHERE status = 'ACTIVE'
                                                ORDER BY name
                                                LIMIT :limit
                                                """;
                        case PRODUCTION ->
                                """
                                                SELECT p.production_no,
                                                       p.batch_no,
                                                       DATE_FORMAT(p.production_at, '%Y-%m-%d %H:%i'),
                                                       p.production_type,
                                                       p.status,
                                                       p.finished_product_code,
                                                       p.finished_product_name,
                                                       CAST(p.qty_produced AS CHAR),
                                                       CAST(COALESCE((SELECT SUM(pi.qty_required) FROM production_items pi WHERE pi.production_id = p.id), 0) AS CHAR),
                                                       CAST(p.total_production_cost AS CHAR),
                                                       CAST(p.wastage_qty AS CHAR),
                                                       COALESCE(u.username, ''),
                                                       COALESCE(au.username, ''),
                                                       COALESCE(p.branch_name, ''),
                                                       COALESCE(DATE_FORMAT(p.expiry_date, '%Y-%m-%d'), ''),
                                                       COALESCE(p.notes, ''),
                                                       COALESCE((
                                                               SELECT GROUP_CONCAT(CONCAT(
                                                                       COALESCE(pi.raw_material_code, ''), '|',
                                                                       COALESCE(pi.raw_material_name, ''), '|',
                                                                       COALESCE(CAST(pi.available_stock AS CHAR), '0'), '|',
                                                                       COALESCE(pi.unit, ''), '|',
                                                                       COALESCE(CAST(pi.qty_required AS CHAR), '0'), '|',
                                                                       COALESCE(CAST(pi.cost_per_unit AS CHAR), '0')
                                                               ) SEPARATOR '\\n')
                                                               FROM production_items pi
                                                               WHERE pi.production_id = p.id
                                                       ), ''),
                                                       COALESCE(p.finished_barcode, ''),
                                                       COALESCE(p.finished_category, ''),
                                                       COALESCE(p.finished_unit, ''),
                                                       COALESCE(DATE_FORMAT(p.packed_date, '%Y-%m-%d'), ''),
                                                       COALESCE(p.image_path, ''),
                                                       CAST(COALESCE(p.packaging_cost, 0) AS CHAR),
                                                       CAST(COALESCE(p.labor_cost, 0) AS CHAR),
                                                       CAST(COALESCE(p.transport_cost, 0) AS CHAR),
                                                       CAST(COALESCE(p.utility_cost, 0) AS CHAR),
                                                       CAST(COALESCE(p.other_cost, 0) AS CHAR),
                                                       COALESCE(p.wastage_type, ''),
                                                       COALESCE(p.wastage_reason, ''),
                                                       CAST(COALESCE(p.suggested_selling_price, 0) AS CHAR),
                                                       CAST(COALESCE(p.profit_margin_pct, 0) AS CHAR),
                                                       COALESCE(p.selling_unit, '')
                                                FROM production p
                                                LEFT JOIN users u ON u.id = p.created_by
                                                LEFT JOIN users au ON au.id = p.approved_by
                                                ORDER BY p.production_at DESC, p.id DESC
                                                LIMIT :limit
                                                """;
                        case CONVERSION_RULES -> """
                                           SELECT CAST(cr.id AS CHAR),
                                                   tp.name,
                                                   sp.name,
                                                   CAST(cr.ratio_decimal AS CHAR),
                                                   sp.unit,
                                                   IF(cr.is_active = 1, 'ACTIVE', 'INACTIVE'),
                                                   tp.product_code,
                                                   sp.product_code,
                                                   COALESCE(cr.description, '')
                                        FROM conversion_rules cr
                                        JOIN products sp ON sp.id = cr.source_product_id
                                        JOIN products tp ON tp.id = cr.target_product_id
                                        ORDER BY tp.name
                                        LIMIT :limit
                                        """;
                        case CONVERSIONS ->
                                """
                                                  SELECT sc.conversion_no,
                                                          DATE_FORMAT(sc.conversion_date, '%Y-%m-%d %H:%i'),
                                                          sp.name,
                                                          tp.name,
                                                          CAST(sc.source_qty_deducted AS CHAR),
                                                          CAST(sc.target_qty_added AS CHAR),
                                                                                                                                                                                                                u.username,
                                                                                                                                                                                                                IF(sc.is_voided = 1, 'VOIDED', 'POSTED')
                                                FROM stock_conversions sc
                                                JOIN products sp ON sp.id = sc.source_product_id
                                                JOIN products tp ON tp.id = sc.target_product_id
                                                  JOIN users u ON u.id = sc.created_by
                                                ORDER BY sc.conversion_date DESC
                                                LIMIT :limit
                                                """;
                        case USERS ->
                                """
                                                SELECT CAST(u.id AS CHAR),
                                                          u.username,
                                                          u.full_name,
                                                          COALESCE(u.email, ''),
                                                          r.name,
                                                          IF(u.is_active = 1, 'ACTIVE', 'INACTIVE'),
                                                                           COALESCE(DATE_FORMAT(u.last_login_at, '%Y-%m-%d %H:%i'), ''),
                                                                           COALESCE((
                                                                                   SELECT GROUP_CONCAT(p.code ORDER BY p.code SEPARATOR ',')
                                                                                   FROM user_permissions up
                                                                                   JOIN permissions p ON p.id = up.permission_id
                                                                                   WHERE up.user_id = u.id AND up.is_allowed = 1
                                                                           ), ''),
                                                                           COALESCE((
                                                                                   SELECT GROUP_CONCAT(p.code ORDER BY p.code SEPARATOR ',')
                                                                                   FROM user_permissions up
                                                                                   JOIN permissions p ON p.id = up.permission_id
                                                                                   WHERE up.user_id = u.id AND up.is_allowed = 0
                                                                           ), '')
                                                FROM users u
                                                JOIN roles r ON r.id = u.role_id
                                                ORDER BY u.username
                                                        LIMIT :limit
                                                """;
                        case POS -> """
                                        SELECT p.name,
                                                CAST(p.current_stock AS CHAR),
                                                CAST(p.selling_price AS CHAR),
                                                p.product_code,
                                                COALESCE(p.barcode, '')
                                        FROM products p
                                        WHERE p.status = 'ACTIVE'
                                        ORDER BY p.name
                                        LIMIT :limit
                                        """;
                        case CUSTOMERS -> """
                                        SELECT c.customer_code,
                                               c.name,
                                               COALESCE(c.phone, ''),
                                               COALESCE(c.email, ''),
                                               CAST(COALESCE(COUNT(DISTINCT s.id), 0) AS CHAR),
                                               CAST(COALESCE(SUM(s.grand_total), 0) AS CHAR),
                                               COALESCE(DATE_FORMAT(MAX(s.sale_date), '%Y-%m-%d'), ''),
                                               c.status
                                        FROM customers c
                                        LEFT JOIN sales s ON s.customer_id = c.id
                                        GROUP BY c.id, c.customer_code, c.name, c.phone, c.email, c.status
                                        ORDER BY c.name
                                        LIMIT :limit
                                        """;
                        default -> "";
                };

                if (sql.isBlank()) {
                        return List.of();
                }

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery(sql)
                                        .setParameter("limit", limit)
                                        .list();

                        List<List<String>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                List<String> mapped = new ArrayList<>();
                                for (Object col : cols) {
                                        mapped.add(Objects.toString(col, ""));
                                }
                                result.add(mapped);
                        }
                        return result;
                }
        }

        @Override
        public List<ProductLookup> searchProducts(String query, int limit) {
                String term = query == null ? "" : query.trim().toLowerCase();

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery("""
                                        SELECT p.id,
                                                   p.product_code,
                                                   COALESCE(p.barcode, ''),
                                                   p.name,
                                                   COALESCE(c.name, p.product_type),
                                                   p.product_type,
                                                   p.unit,
                                                   CAST(p.selling_price AS CHAR),
                                                   CAST(p.current_stock AS CHAR)
                                        FROM products p
                                        LEFT JOIN categories c ON c.id = p.category_id
                                        WHERE p.status = 'ACTIVE'
                                          AND (
                                                        :query = ''
                                                        OR LOWER(p.name) LIKE :likeQuery
                                                        OR LOWER(p.product_code) LIKE :likeQuery
                                                        OR LOWER(COALESCE(p.barcode, '')) LIKE :likeQuery
                                                        OR LOWER(COALESCE(c.name, '')) LIKE :likeQuery
                                                  )
                                        ORDER BY p.name
                                        LIMIT :limit
                                        """)
                                        .setParameter("query", term)
                                        .setParameter("likeQuery", "%" + term + "%")
                                        .setParameter("limit", limit)
                                        .list();

                        List<ProductLookup> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(new ProductLookup(
                                                ((Number) cols[0]).longValue(),
                                                Objects.toString(cols[1], ""),
                                                Objects.toString(cols[2], ""),
                                                Objects.toString(cols[3], ""),
                                                Objects.toString(cols[4], ""),
                                                Objects.toString(cols[5], ""),
                                                Objects.toString(cols[6], ""),
                                                toDecimal(cols[7]),
                                                toDecimal(cols[8])));
                        }
                        return result;
                }
        }

        @Override
        public String previewNextProductCode() {
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        Number nextAutoIncrement = (Number) session.createNativeQuery(
                                        """
                                                        SELECT COALESCE(AUTO_INCREMENT, 1)
                                                        FROM information_schema.TABLES
                                                        WHERE TABLE_SCHEMA = DATABASE()
                                                          AND TABLE_NAME = 'products'
                                                        """)
                                        .uniqueResult();
                        long next = nextAutoIncrement == null ? 1L : nextAutoIncrement.longValue();
                        return "PRD" + String.format("%04d", next);
                }
        }

        @Override
        public Optional<CustomerLookupResult> findCustomerByPhone(String phone) {
                String normalized = normalizePhone(phone);
                if (normalized.isBlank()) {
                        return Optional.empty();
                }

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        Object row = session
                                        .createNativeQuery(
                                                        """
                                                                        SELECT c.id,
                                                                               c.customer_code,
                                                                               c.name,
                                                                               COALESCE(c.phone, '')
                                                                        FROM customers c
                                                                        WHERE c.status = 'ACTIVE'
                                                                          AND REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(COALESCE(c.phone, ''), ' ', ''), '-', ''), '(', ''), ')', ''), '+', '') = :normalized
                                                                        ORDER BY c.name
                                                                        LIMIT 1
                                                                        """)
                                        .setParameter("normalized", normalized)
                                        .uniqueResult();

                        if (!(row instanceof Object[] cols)) {
                                return Optional.empty();
                        }

                        Long id = cols[0] == null ? null : ((Number) cols[0]).longValue();
                        if (id == null) {
                                return Optional.empty();
                        }

                        return Optional.of(new CustomerLookupResult(
                                        id,
                                        Objects.toString(cols[1], ""),
                                        Objects.toString(cols[2], ""),
                                        Objects.toString(cols[3], "")));
                }
        }

        @Override
        public List<List<String>> purchaseRows(PurchaseFilter filter, int limit) {
                StringBuilder where = new StringBuilder(" WHERE 1=1 ");

                if (filter != null) {
                        if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                                where.append(" AND (LOWER(p.purchase_no) LIKE :search OR LOWER(COALESCE(s.name, '')) LIKE :search) ");
                        }
                        if (filter.supplierCode() != null && !filter.supplierCode().isBlank()
                                        && !"ALL".equalsIgnoreCase(filter.supplierCode())) {
                                where.append(" AND s.supplier_code = :supplierCode ");
                        }
                        if (filter.paymentStatus() != null && !filter.paymentStatus().isBlank()
                                        && !"ALL".equalsIgnoreCase(filter.paymentStatus())) {
                                where.append(" AND UPPER(COALESCE(p.payment_status, 'UNPAID')) = :paymentStatus ");
                        }
                        if (filter.fromDate() != null) {
                                where.append(" AND p.purchase_date >= :fromDate ");
                        }
                        if (filter.toDate() != null) {
                                where.append(" AND p.purchase_date <= :toDate ");
                        }
                }

                String sql = """
                                SELECT p.purchase_no,
                                       s.name,
                                       DATE_FORMAT(p.purchase_date, '%Y-%m-%d %H:%i'),
                                       CAST(p.grand_total AS CHAR),
                                       COALESCE(p.payment_status, 'UNPAID')
                                FROM purchases p
                                JOIN suppliers s ON s.id = p.supplier_id
                                """ + where + " ORDER BY p.purchase_date DESC LIMIT :limit";

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        if (filter != null) {
                                if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                                        query.setParameter("search",
                                                        "%" + filter.searchTerm().trim().toLowerCase() + "%");
                                }
                                if (filter.supplierCode() != null && !filter.supplierCode().isBlank()
                                                && !"ALL".equalsIgnoreCase(filter.supplierCode())) {
                                        query.setParameter("supplierCode", filter.supplierCode().trim());
                                }
                                if (filter.paymentStatus() != null && !filter.paymentStatus().isBlank()
                                                && !"ALL".equalsIgnoreCase(filter.paymentStatus())) {
                                        query.setParameter("paymentStatus",
                                                        filter.paymentStatus().trim().toUpperCase());
                                }
                                if (filter.fromDate() != null) {
                                        query.setParameter("fromDate",
                                                        LocalDateTime.of(filter.fromDate(), LocalTime.MIN));
                                }
                                if (filter.toDate() != null) {
                                        query.setParameter("toDate", LocalDateTime.of(filter.toDate(), LocalTime.MAX));
                                }
                        }
                        query.setParameter("limit", limit);

                        List<?> rows = query.list();
                        List<List<String>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                List<String> mapped = new ArrayList<>();
                                for (Object col : cols) {
                                        mapped.add(Objects.toString(col, ""));
                                }
                                result.add(mapped);
                        }
                        return result;
                }
        }

        @Override
        public Optional<PurchaseRecordDetail> purchaseDetail(String purchaseNo) {
                if (purchaseNo == null || purchaseNo.isBlank()) {
                        return Optional.empty();
                }

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        Object row = session.createNativeQuery("""
                                        SELECT p.id,
                                               p.purchase_no,
                                               s.supplier_code,
                                               s.name,
                                               DATE_FORMAT(p.purchase_date, '%Y-%m-%d %H:%i'),
                                               CAST(p.grand_total AS CHAR),
                                               COALESCE(p.payment_status, 'UNPAID'),
                                               COALESCE(p.payment_method, 'CASH'),
                                               CAST(COALESCE(p.paid_amount, 0) AS CHAR),
                                               CAST(COALESCE(p.due_amount, p.grand_total) AS CHAR)
                                        FROM purchases p
                                        JOIN suppliers s ON s.id = p.supplier_id
                                        WHERE p.purchase_no = :purchaseNo
                                        LIMIT 1
                                        """)
                                        .setParameter("purchaseNo", purchaseNo.trim())
                                        .uniqueResult();

                        if (row == null) {
                                return Optional.empty();
                        }

                        Object[] cols = (Object[]) row;
                        Long purchaseId = ((Number) cols[0]).longValue();

                        List<?> itemRows = session.createNativeQuery("""
                                        SELECT p.product_code,
                                               p.name,
                                               CAST(pi.qty AS CHAR),
                                               CAST(pi.unit_cost AS CHAR),
                                               CAST(pi.line_total AS CHAR)
                                        FROM purchase_items pi
                                        JOIN products p ON p.id = pi.product_id
                                        WHERE pi.purchase_id = :purchaseId
                                        ORDER BY pi.id
                                        """)
                                        .setParameter("purchaseId", purchaseId)
                                        .list();

                        List<PurchaseItemDetail> items = new ArrayList<>();
                        for (Object itemRow : itemRows) {
                                Object[] itemCols = (Object[]) itemRow;
                                items.add(new PurchaseItemDetail(
                                                Objects.toString(itemCols[0], ""),
                                                Objects.toString(itemCols[1], ""),
                                                toDecimal(itemCols[2]),
                                                toDecimal(itemCols[3]),
                                                toDecimal(itemCols[4])));
                        }

                        return Optional.of(new PurchaseRecordDetail(
                                        purchaseId,
                                        Objects.toString(cols[1], ""),
                                        Objects.toString(cols[2], ""),
                                        Objects.toString(cols[3], ""),
                                        Objects.toString(cols[4], ""),
                                        toDecimal(cols[5]),
                                        Objects.toString(cols[6], "UNPAID"),
                                        Objects.toString(cols[7], "CASH"),
                                        toDecimal(cols[8]),
                                        toDecimal(cols[9]),
                                        items));
                }
        }

        @Override
        public List<List<String>> stockOverviewRows(String searchTerm, String stockStatus, String categoryName,
                        int limit) {
                StringBuilder where = new StringBuilder(" WHERE p.status = 'ACTIVE' ");
                if (searchTerm != null && !searchTerm.isBlank()) {
                        where.append(" AND (LOWER(p.name) LIKE :search OR LOWER(p.product_code) LIKE :search) ");
                }
                if (categoryName != null && !categoryName.isBlank() && !"ALL".equalsIgnoreCase(categoryName)) {
                        where.append(" AND c.name = :categoryName ");
                }

                String stockExpr = "CASE WHEN p.current_stock <= 0 THEN 'OUT' WHEN p.current_stock <= p.min_stock_level THEN 'LOW' ELSE 'NORMAL' END";
                if (stockStatus != null && !stockStatus.isBlank() && !"ALL".equalsIgnoreCase(stockStatus)) {
                        where.append(" AND ").append(stockExpr).append(" = :stockStatus ");
                }

                String sql = """
                                SELECT p.name,
                                       COALESCE(c.name, ''),
                                       CAST(p.current_stock AS CHAR),
                                       p.unit,
                                       CAST(p.min_stock_level AS CHAR),
                                       """ + stockExpr + "," + """
                                       p.product_code
                                FROM products p
                                LEFT JOIN categories c ON c.id = p.category_id
                                """ + where + " ORDER BY p.name LIMIT :limit";

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        if (searchTerm != null && !searchTerm.isBlank()) {
                                query.setParameter("search", "%" + searchTerm.trim().toLowerCase() + "%");
                        }
                        if (categoryName != null && !categoryName.isBlank() && !"ALL".equalsIgnoreCase(categoryName)) {
                                query.setParameter("categoryName", categoryName.trim());
                        }
                        if (stockStatus != null && !stockStatus.isBlank() && !"ALL".equalsIgnoreCase(stockStatus)) {
                                query.setParameter("stockStatus", stockStatus.trim().toUpperCase());
                        }
                        query.setParameter("limit", limit);

                        List<?> rows = query.list();
                        List<List<String>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                List<String> mapped = new ArrayList<>();
                                for (Object col : cols) {
                                        mapped.add(Objects.toString(col, ""));
                                }
                                result.add(mapped);
                        }
                        return result;
                }
        }

        @Override
        public List<List<String>> stockHistoryRows(String productCode, String movementType, int limit) {
                StringBuilder where = new StringBuilder(" WHERE 1=1 ");
                if (productCode != null && !productCode.isBlank()) {
                        where.append(" AND p.product_code = :productCode ");
                }
                if (movementType != null && !movementType.isBlank() && !"ALL".equalsIgnoreCase(movementType)) {
                        where.append(" AND sm.movement_type = :movementType ");
                }

                String sql = """
                                SELECT DATE_FORMAT(sm.created_at, '%Y-%m-%d %H:%i'),
                                       p.product_code,
                                       p.name,
                                       sm.movement_type,
                                       CAST(sm.qty_in AS CHAR),
                                       CAST(sm.qty_out AS CHAR),
                                       CAST(sm.balance_after AS CHAR),
                                       COALESCE(sm.ref_type, ''),
                                       COALESCE(CAST(sm.ref_id AS CHAR), ''),
                                       COALESCE(sm.reason, '')
                                FROM stock_movements sm
                                JOIN products p ON p.id = sm.product_id
                                """ + where + " ORDER BY sm.created_at DESC LIMIT :limit";

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        if (productCode != null && !productCode.isBlank()) {
                                query.setParameter("productCode", productCode.trim());
                        }
                        if (movementType != null && !movementType.isBlank() && !"ALL".equalsIgnoreCase(movementType)) {
                                query.setParameter("movementType", movementType.trim().toUpperCase());
                        }
                        query.setParameter("limit", limit);

                        List<?> rows = query.list();
                        List<List<String>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                List<String> mapped = new ArrayList<>();
                                for (Object col : cols) {
                                        mapped.add(Objects.toString(col, ""));
                                }
                                result.add(mapped);
                        }
                        return result;
                }
        }

        @Override
        public Map<String, String> settings() {
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery("""
                                        SELECT `key`, COALESCE(value_text, '')
                                        FROM settings
                                        ORDER BY `key`
                                        """).list();
                        Map<String, String> mapped = new LinkedHashMap<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                mapped.put(Objects.toString(cols[0], ""), Objects.toString(cols[1], ""));
                        }
                        return mapped;
                }
        }

        @Override
        public List<SalesHistoryRow> salesHistory(SalesHistoryFilter filter, int pageSize, int offset) {
                String where = salesWhereClause(filter);
                String sql = """
                                        SELECT s.id,
                                               s.invoice_no,
                                               DATE_FORMAT(s.sale_date, '%Y-%m-%d %H:%i'),
                                               COALESCE(c.name, 'Walk-in'),
                                               CAST(s.grand_total AS CHAR),
                                               COALESCE(sp.payment_method, 'CASH'),
                                               CAST(s.discount_total AS CHAR),
                                               CASE
                                                   WHEN s.payment_status = 'REFUNDED' THEN 'REFUNDED'
                                                   WHEN s.payment_status = 'CANCELLED' THEN 'CANCELLED'
                                                   ELSE 'COMPLETED'
                                               END,
                                               u.full_name
                                        FROM sales s
                                        LEFT JOIN customers c ON c.id = s.customer_id
                                        LEFT JOIN users u ON u.id = s.created_by
                                        LEFT JOIN (
                                            SELECT sale_id, MIN(payment_method) AS payment_method
                                            FROM sale_payments
                                            GROUP BY sale_id
                                        ) sp ON sp.sale_id = s.id
                                """ + where + " ORDER BY s.sale_date DESC LIMIT :limit OFFSET :offset";

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        bindSalesFilter(query, filter);
                        query.setParameter("limit", pageSize);
                        query.setParameter("offset", offset);

                        List<?> rows = query.list();
                        List<SalesHistoryRow> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(new SalesHistoryRow(
                                                ((Number) cols[0]).longValue(),
                                                Objects.toString(cols[1], ""),
                                                Objects.toString(cols[2], ""),
                                                Objects.toString(cols[3], ""),
                                                toDecimal(cols[4]),
                                                Objects.toString(cols[5], "CASH"),
                                                toDecimal(cols[6]),
                                                Objects.toString(cols[7], "COMPLETED"),
                                                Objects.toString(cols[8], "")));
                        }
                        return result;
                }
        }

        @Override
        public long salesHistoryCount(SalesHistoryFilter filter) {
                String where = salesWhereClause(filter);
                String sql = """
                                        SELECT COUNT(*)
                                        FROM sales s
                                        LEFT JOIN customers c ON c.id = s.customer_id
                                        LEFT JOIN users u ON u.id = s.created_by
                                        LEFT JOIN (
                                            SELECT sale_id, MIN(payment_method) AS payment_method
                                            FROM sale_payments
                                            GROUP BY sale_id
                                        ) sp ON sp.sale_id = s.id
                                """ + where;

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        bindSalesFilter(query, filter);
                        Number count = (Number) query.uniqueResult();
                        return count == null ? 0 : count.longValue();
                }
        }

        @Override
        public Optional<SalesHistoryDetail> salesDetail(String invoiceNo) {
                if (invoiceNo == null || invoiceNo.isBlank()) {
                        return Optional.empty();
                }

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        Object row = session.createNativeQuery("""
                                        SELECT s.id,
                                               s.invoice_no,
                                               DATE_FORMAT(s.sale_date, '%Y-%m-%d %H:%i'),
                                               COALESCE(c.name, 'Walk-in'),
                                               COALESCE(u.full_name, ''),
                                               COALESCE(sp.payment_method, 'CASH'),
                                               CAST(s.subtotal AS CHAR),
                                               CAST(s.discount_total AS CHAR),
                                               CAST(s.tax_total AS CHAR),
                                               CAST(s.grand_total AS CHAR),
                                               CAST(COALESCE(sp.amount, s.grand_total) AS CHAR),
                                               CASE
                                                   WHEN s.payment_status = 'REFUNDED' THEN 'REFUNDED'
                                                   WHEN s.payment_status = 'CANCELLED' THEN 'CANCELLED'
                                                   ELSE 'COMPLETED'
                                               END
                                        FROM sales s
                                        LEFT JOIN customers c ON c.id = s.customer_id
                                        LEFT JOIN users u ON u.id = s.created_by
                                        LEFT JOIN (
                                            SELECT sale_id, MIN(payment_method) AS payment_method, SUM(amount) AS amount
                                            FROM sale_payments
                                            GROUP BY sale_id
                                        ) sp ON sp.sale_id = s.id
                                        WHERE s.invoice_no = :invoiceNo
                                        LIMIT 1
                                        """)
                                        .setParameter("invoiceNo", invoiceNo.trim())
                                        .uniqueResult();

                        if (row == null) {
                                return Optional.empty();
                        }

                        Object[] header = (Object[]) row;
                        Long saleId = ((Number) header[0]).longValue();
                        List<SalesHistoryItem> items = new ArrayList<>();

                        List<?> itemRows = session.createNativeQuery("""
                                        SELECT p.name,
                                               CAST(si.qty AS CHAR),
                                               CAST(si.unit_price AS CHAR),
                                               CAST(si.line_total AS CHAR)
                                        FROM sale_items si
                                        JOIN products p ON p.id = si.product_id
                                        WHERE si.sale_id = :saleId
                                        ORDER BY si.id
                                        """)
                                        .setParameter("saleId", saleId)
                                        .list();

                        for (Object itemRow : itemRows) {
                                Object[] cols = (Object[]) itemRow;
                                items.add(new SalesHistoryItem(
                                                Objects.toString(cols[0], ""),
                                                toDecimal(cols[1]),
                                                toDecimal(cols[2]),
                                                toDecimal(cols[3])));
                        }

                        BigDecimal paidAmount = toDecimal(header[10]);
                        String paymentMethod = Objects.toString(header[5], "CASH");
                        BigDecimal cashGiven = "CASH".equalsIgnoreCase(paymentMethod) ? paidAmount : BigDecimal.ZERO;
                        BigDecimal balance = "CASH".equalsIgnoreCase(paymentMethod)
                                        ? cashGiven.subtract(toDecimal(header[9]))
                                        : BigDecimal.ZERO;

                        return Optional.of(new SalesHistoryDetail(
                                        saleId,
                                        Objects.toString(header[1], ""),
                                        Objects.toString(header[2], ""),
                                        Objects.toString(header[3], "Walk-in"),
                                        Objects.toString(header[4], ""),
                                        paymentMethod,
                                        toDecimal(header[6]),
                                        toDecimal(header[7]),
                                        toDecimal(header[8]),
                                        toDecimal(header[9]),
                                        paidAmount,
                                        cashGiven,
                                        balance,
                                        Objects.toString(header[11], "COMPLETED"),
                                        items));
                }
        }

        @Override
        public SalesDailySummary salesSummary(SalesHistoryFilter filter) {
                String where = salesWhereClause(filter);

                String totalsSql = """
                                        SELECT COALESCE(SUM(s.grand_total), 0),
                                               COUNT(*),
                                               COALESCE(SUM(s.discount_total), 0)
                                        FROM sales s
                                        LEFT JOIN customers c ON c.id = s.customer_id
                                        LEFT JOIN users u ON u.id = s.created_by
                                        LEFT JOIN (
                                            SELECT sale_id, MIN(payment_method) AS payment_method
                                            FROM sale_payments
                                            GROUP BY sale_id
                                        ) sp ON sp.sale_id = s.id
                                """ + where;

                String profitSql = """
                                        SELECT COALESCE(SUM((si.line_total) - (si.qty * COALESCE(p.cost_price, 0))), 0)
                                        FROM sales s
                                        JOIN sale_items si ON si.sale_id = s.id
                                        JOIN products p ON p.id = si.product_id
                                        LEFT JOIN customers c ON c.id = s.customer_id
                                        LEFT JOIN users u ON u.id = s.created_by
                                        LEFT JOIN (
                                            SELECT sale_id, MIN(payment_method) AS payment_method
                                            FROM sale_payments
                                            GROUP BY sale_id
                                        ) sp ON sp.sale_id = s.id
                                """ + where;

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> totalsQuery = session.createNativeQuery(totalsSql);
                        bindSalesFilter(totalsQuery, filter);
                        Object totalsRaw = totalsQuery.uniqueResult();
                        Object[] totals = totalsRaw instanceof Object[] array ? array : null;

                        NativeQuery<?> profitQuery = session.createNativeQuery(profitSql);
                        bindSalesFilter(profitQuery, filter);
                        Object estimatedProfitRaw = profitQuery.uniqueResult();

                        BigDecimal totalSales = totals != null && totals.length > 0 ? toDecimal(totals[0])
                                        : BigDecimal.ZERO;
                        long totalTransactions = totals != null && totals.length > 1
                                        && totals[1] instanceof Number number
                                                        ? number.longValue()
                                                        : 0L;
                        BigDecimal totalDiscount = totals != null && totals.length > 2 ? toDecimal(totals[2])
                                        : BigDecimal.ZERO;
                        BigDecimal estimatedProfit = toDecimal(estimatedProfitRaw);

                        return new SalesDailySummary(totalSales, totalTransactions, totalDiscount, estimatedProfit);
                }
        }

        private String salesWhereClause(SalesHistoryFilter filter) {
                StringBuilder where = new StringBuilder(" WHERE 1=1 ");

                if (filter == null) {
                        return where.toString();
                }

                if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                        where.append(" AND (LOWER(s.invoice_no) LIKE :search OR LOWER(COALESCE(c.name, '')) LIKE :search) ");
                }

                String dateRange = filter.dateRange() == null ? "ALL" : filter.dateRange().toUpperCase();
                switch (dateRange) {
                        case "TODAY" -> where.append(" AND DATE(s.sale_date) = CURDATE() ");
                        case "YESTERDAY" ->
                                where.append(" AND DATE(s.sale_date) = DATE_SUB(CURDATE(), INTERVAL 1 DAY) ");
                        case "THIS_MONTH" -> where.append(
                                        " AND YEAR(s.sale_date) = YEAR(CURDATE()) AND MONTH(s.sale_date) = MONTH(CURDATE()) ");
                        case "CUSTOM" -> {
                                if (filter.fromDate() != null) {
                                        where.append(" AND s.sale_date >= :fromDate ");
                                }
                                if (filter.toDate() != null) {
                                        where.append(" AND s.sale_date <= :toDate ");
                                }
                        }
                        default -> {
                        }
                }

                if (filter.paymentMethod() != null && !filter.paymentMethod().isBlank()
                                && !"ALL".equalsIgnoreCase(filter.paymentMethod())) {
                        where.append(" AND UPPER(COALESCE(sp.payment_method, 'CASH')) = :paymentMethod ");
                }

                if (filter.status() != null && !filter.status().isBlank() && !"ALL".equalsIgnoreCase(filter.status())) {
                        String status = filter.status().toUpperCase();
                        if ("COMPLETED".equals(status)) {
                                where.append(" AND s.payment_status NOT IN ('REFUNDED', 'CANCELLED') ");
                        } else if ("REFUNDED".equals(status)) {
                                where.append(" AND s.payment_status = 'REFUNDED' ");
                        } else if ("CANCELLED".equals(status)) {
                                where.append(" AND s.payment_status = 'CANCELLED' ");
                        }
                }

                if (filter.cashier() != null && !filter.cashier().isBlank()) {
                        where.append(" AND LOWER(COALESCE(u.full_name, '')) LIKE :cashier ");
                }

                return where.toString();
        }

        private void bindSalesFilter(NativeQuery<?> query, SalesHistoryFilter filter) {
                if (filter == null) {
                        return;
                }

                if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                        query.setParameter("search", "%" + filter.searchTerm().trim().toLowerCase() + "%");
                }

                if ("CUSTOM".equalsIgnoreCase(filter.dateRange())) {
                        if (filter.fromDate() != null) {
                                query.setParameter("fromDate", LocalDateTime.of(filter.fromDate(), LocalTime.MIN));
                        }
                        if (filter.toDate() != null) {
                                query.setParameter("toDate", LocalDateTime.of(filter.toDate(), LocalTime.MAX));
                        }
                }

                if (filter.paymentMethod() != null && !filter.paymentMethod().isBlank()
                                && !"ALL".equalsIgnoreCase(filter.paymentMethod())) {
                        query.setParameter("paymentMethod", filter.paymentMethod().toUpperCase());
                }

                if (filter.cashier() != null && !filter.cashier().isBlank()) {
                        query.setParameter("cashier", "%" + filter.cashier().trim().toLowerCase() + "%");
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

        private LocalDate toLocalDate(Object value) {
                if (value == null) {
                        return null;
                }
                if (value instanceof java.sql.Date date) {
                        return date.toLocalDate();
                }
                if (value instanceof java.sql.Timestamp timestamp) {
                        return timestamp.toLocalDateTime().toLocalDate();
                }
                return LocalDate.parse(value.toString());
        }

        private YearMonth toYearMonth(Object yearRaw, Object monthRaw) {
                if (!(yearRaw instanceof Number yearNum) || !(monthRaw instanceof Number monthNum)) {
                        return null;
                }
                return YearMonth.of(yearNum.intValue(), monthNum.intValue());
        }

        private String normalizePhone(String raw) {
                if (raw == null) {
                        return "";
                }
                return raw.replaceAll("[^0-9]", "");
        }

        @Override
        public Map<String, Object> getTodaysPettyCash(Long userId) {
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        Object row = session.createNativeQuery("""
                                        SELECT cr.id,
                                               cr.user_id,
                                               u.full_name,
                                               cr.opening_amount,
                                               cr.closing_amount,
                                               cr.expected_amount,
                                               cr.difference_amount,
                                               cr.status,
                                               cr.open_time,
                                               cr.close_time,
                                               COALESCE(cr.open_notes, ''),
                                               COALESCE(cr.close_notes, '')
                                        FROM cash_register cr
                                        JOIN users u ON u.id = cr.user_id
                                        WHERE user_id = :userId
                                        AND DATE(open_time) = CURDATE()
                                        ORDER BY open_time DESC
                                        LIMIT 1
                                        """)
                                        .setParameter("userId", userId)
                                        .uniqueResult();

                        if (row == null) {
                                return null;
                        }

                        Object[] cols = (Object[]) row;
                        return Map.ofEntries(
                                        Map.entry("id", ((Number) cols[0]).longValue()),
                                        Map.entry("userId", ((Number) cols[1]).longValue()),
                                        Map.entry("cashierName", Objects.toString(cols[2], "")),
                                        Map.entry("openingAmount", toDecimal(cols[3]).toPlainString()),
                                        Map.entry("closingAmount",
                                                        cols[4] != null ? toDecimal(cols[4]).toPlainString() : ""),
                                        Map.entry("expectedAmount",
                                                        cols[5] != null ? toDecimal(cols[5]).toPlainString() : ""),
                                        Map.entry("difference",
                                                        cols[6] != null ? toDecimal(cols[6]).toPlainString() : ""),
                                        Map.entry("status", Objects.toString(cols[7], "pending_open")),
                                        Map.entry("openTime", Objects.toString(cols[8], "")),
                                        Map.entry("closeTime", Objects.toString(cols[9], "")),
                                        Map.entry("openNotes", Objects.toString(cols[10], "")),
                                        Map.entry("closeNotes", Objects.toString(cols[11], "")));
                }
        }

        @Override
        public List<Map<String, Object>> getPendingPettyCashRequests(int limit) {
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session
                                        .createNativeQuery(
                                                        """
                                                                        SELECT cr.id, cr.user_id, u.full_name, cr.opening_amount,
                                                                               DATE_FORMAT(cr.open_time, '%Y-%m-%d %H:%i'), COALESCE(cr.open_notes, '')
                                                                        FROM cash_register cr
                                                                        JOIN users u ON u.id = cr.user_id
                                                                                                                                                                                                JOIN roles r ON r.id = u.role_id
                                                                        WHERE cr.status = 'pending_open'
                                                                                                                                                                                                        AND UPPER(r.name) = 'CASHIER'
                                                                        ORDER BY cr.open_time DESC
                                                                        LIMIT :limit
                                                                        """)
                                        .setParameter("limit", limit)
                                        .list();

                        List<Map<String, Object>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(Map.ofEntries(
                                                Map.entry("id", ((Number) cols[0]).longValue()),
                                                Map.entry("userId", ((Number) cols[1]).longValue()),
                                                Map.entry("cashierName", Objects.toString(cols[2], "")),
                                                Map.entry("amount", toDecimal(cols[3]).toPlainString()),
                                                Map.entry("createdAt", Objects.toString(cols[4], "")),
                                                Map.entry("notes", Objects.toString(cols[5], ""))));
                        }
                        return result;
                }
        }

        @Override
        public List<Map<String, Object>> getPendingCloseRegisterRequests(int limit) {
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session
                                        .createNativeQuery(
                                                        """
                                                                        SELECT cr.id,
                                                                               cr.user_id,
                                                                               u.full_name,
                                                                               cr.opening_amount,
                                                                               cr.closing_amount,
                                                                               cr.expected_amount,
                                                                               cr.difference_amount,
                                                                               DATE_FORMAT(cr.close_time, '%Y-%m-%d %H:%i'),
                                                                               COALESCE(cr.close_notes, '')
                                                                        FROM cash_register cr
                                                                        JOIN users u ON u.id = cr.user_id
                                                                                                                                                                                                JOIN roles r ON r.id = u.role_id
                                                                        WHERE cr.status = 'pending_close'
                                                                                                                                                                                                        AND UPPER(r.name) = 'CASHIER'
                                                                        ORDER BY cr.close_time DESC
                                                                        LIMIT :limit
                                                                        """)
                                        .setParameter("limit", limit)
                                        .list();

                        List<Map<String, Object>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(Map.ofEntries(
                                                Map.entry("id", ((Number) cols[0]).longValue()),
                                                Map.entry("userId", ((Number) cols[1]).longValue()),
                                                Map.entry("cashierName", Objects.toString(cols[2], "")),
                                                Map.entry("opening", toDecimal(cols[3]).toPlainString()),
                                                Map.entry("closing", toDecimal(cols[4]).toPlainString()),
                                                Map.entry("expected", toDecimal(cols[5]).toPlainString()),
                                                Map.entry("difference", toDecimal(cols[6]).toPlainString()),
                                                Map.entry("closeTime", Objects.toString(cols[7], "")),
                                                Map.entry("notes", Objects.toString(cols[8], ""))));
                        }
                        return result;
                }
        }

        @Override
        public List<Map<String, Object>> getPettyCashHistory(Long userId, String status, int limit, int offset) {
                StringBuilder where = new StringBuilder(" WHERE cr.user_id = :userId ");
                if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                        where.append(" AND cr.status = :status ");
                }

                String sql = """
                                SELECT cr.id,
                                       cr.opening_amount,
                                       cr.closing_amount,
                                       cr.status,
                                       DATE_FORMAT(cr.open_time, '%Y-%m-%d'),
                                       DATE_FORMAT(cr.close_time, '%Y-%m-%d %H:%i'),
                                       CASE
                                               WHEN cr.status = 'approved_close' THEN COALESCE(u_close.full_name, '-')
                                               ELSE COALESCE(u_open.full_name, '-')
                                       END
                                FROM cash_register cr
                                LEFT JOIN users u_open ON u_open.id = cr.approved_open_by
                                LEFT JOIN users u_close ON u_close.id = cr.approved_close_by
                                """ + where + " ORDER BY cr.open_time DESC LIMIT :limit OFFSET :offset";

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        query.setParameter("userId", userId);
                        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                                query.setParameter("status", status.trim().toUpperCase());
                        }
                        query.setParameter("limit", limit);
                        query.setParameter("offset", offset);

                        List<?> rows = query.list();
                        List<Map<String, Object>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(Map.ofEntries(
                                                Map.entry("id", ((Number) cols[0]).longValue()),
                                                Map.entry("opening", toDecimal(cols[1]).toPlainString()),
                                                Map.entry("closing",
                                                                cols[2] != null ? toDecimal(cols[2]).toPlainString()
                                                                                : "-"),
                                                Map.entry("status", Objects.toString(cols[3], "")),
                                                Map.entry("date", Objects.toString(cols[4], "")),
                                                Map.entry("approvedAt", Objects.toString(cols[5], "-")),
                                                Map.entry("approvedBy", Objects.toString(cols[6], "-"))));
                        }
                        return result;
                }
        }

        @Override
        public List<Map<String, Object>> salesReturns(LocalDate fromDate, LocalDate toDate, String status, int limit) {
                StringBuilder where = new StringBuilder(" WHERE 1=1 ");
                if (fromDate != null) {
                        where.append(" AND sr.return_date >= :fromDate ");
                }
                if (toDate != null) {
                        where.append(" AND sr.return_date <= :toDate ");
                }
                if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                        where.append(" AND sr.approval_status = :status ");
                }

                String sql = """
                                SELECT sr.return_number,
                                       s.invoice_no,
                                       DATE_FORMAT(sr.return_date, '%Y-%m-%d %H:%i'),
                                       CAST(sr.total_return_amount AS CHAR),
                                       COALESCE(sr.reason_category, ''),
                                       sr.approval_status,
                                       COALESCE(sr.refund_method, ''),
                                       CAST(COALESCE(sr.refund_amount, 0) AS CHAR),
                                       CAST(COALESCE(sr.credit_amount, 0) AS CHAR)
                                FROM sales_returns sr
                                JOIN sales s ON s.id = sr.original_sale_id
                                """ + where + " ORDER BY sr.return_date DESC LIMIT :limit";

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        if (fromDate != null) {
                                query.setParameter("fromDate", LocalDateTime.of(fromDate, LocalTime.MIN));
                        }
                        if (toDate != null) {
                                query.setParameter("toDate", LocalDateTime.of(toDate, LocalTime.MAX));
                        }
                        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                                query.setParameter("status", status.trim().toUpperCase());
                        }
                        query.setParameter("limit", Math.max(1, limit));

                        List<?> rows = query.list();
                        List<Map<String, Object>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(Map.ofEntries(
                                                Map.entry("returnNumber", Objects.toString(cols[0], "")),
                                                Map.entry("invoiceNo", Objects.toString(cols[1], "")),
                                                Map.entry("returnDate", Objects.toString(cols[2], "")),
                                                Map.entry("amount", toDecimal(cols[3]).toPlainString()),
                                                Map.entry("reason", Objects.toString(cols[4], "")),
                                                Map.entry("status", Objects.toString(cols[5], "PENDING")),
                                                Map.entry("resolution", Objects.toString(cols[6], "")),
                                                Map.entry("refundAmount", toDecimal(cols[7]).toPlainString()),
                                                Map.entry("creditAmount", toDecimal(cols[8]).toPlainString())));
                        }
                        return result;
                }
        }

        @Override
        public List<Map<String, Object>> purchaseReturns(String supplierCode, String status, int limit) {
                StringBuilder where = new StringBuilder(" WHERE 1=1 ");
                if (supplierCode != null && !supplierCode.isBlank() && !"ALL".equalsIgnoreCase(supplierCode)) {
                        where.append(" AND s.supplier_code = :supplierCode ");
                }
                if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                        where.append(" AND pr.approval_status = :status ");
                }

                String sql = """
                                SELECT pr.return_number,
                                       p.purchase_no,
                                       s.name,
                                       DATE_FORMAT(pr.return_date, '%Y-%m-%d %H:%i'),
                                       CAST(pr.total_return_amount AS CHAR),
                                       pr.approval_status,
                                       COALESCE(pr.reason_category, '')
                                FROM purchase_returns pr
                                JOIN purchases p ON p.id = pr.original_purchase_id
                                JOIN suppliers s ON s.id = pr.supplier_id
                                """ + where + " ORDER BY pr.return_date DESC LIMIT :limit";

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> query = session.createNativeQuery(sql);
                        if (supplierCode != null && !supplierCode.isBlank() && !"ALL".equalsIgnoreCase(supplierCode)) {
                                query.setParameter("supplierCode", supplierCode.trim());
                        }
                        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                                query.setParameter("status", status.trim().toUpperCase());
                        }
                        query.setParameter("limit", Math.max(1, limit));

                        List<?> rows = query.list();
                        List<Map<String, Object>> result = new ArrayList<>();
                        for (Object row : rows) {
                                Object[] cols = (Object[]) row;
                                result.add(Map.ofEntries(
                                                Map.entry("returnNumber", Objects.toString(cols[0], "")),
                                                Map.entry("purchaseNo", Objects.toString(cols[1], "")),
                                                Map.entry("supplier", Objects.toString(cols[2], "")),
                                                Map.entry("returnDate", Objects.toString(cols[3], "")),
                                                Map.entry("amount", toDecimal(cols[4]).toPlainString()),
                                                Map.entry("status", Objects.toString(cols[5], "PENDING")),
                                                Map.entry("reason", Objects.toString(cols[6], ""))));
                        }
                        return result;
                }
        }

        @Override
        public Map<String, String> returnsAnalytics(LocalDate fromDate, LocalDate toDate) {
                StringBuilder salesWhere = new StringBuilder(" WHERE 1=1 ");
                StringBuilder purchaseWhere = new StringBuilder(" WHERE 1=1 ");
                if (fromDate != null) {
                        salesWhere.append(" AND return_date >= :fromDate ");
                        purchaseWhere.append(" AND return_date >= :fromDate ");
                }
                if (toDate != null) {
                        salesWhere.append(" AND return_date <= :toDate ");
                        purchaseWhere.append(" AND return_date <= :toDate ");
                }

                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        NativeQuery<?> salesQuery = session.createNativeQuery(
                                        "SELECT COUNT(*), COALESCE(SUM(total_return_amount), 0), COALESCE(SUM(refund_amount), 0) FROM sales_returns"
                                                        + salesWhere);
                        NativeQuery<?> purchaseQuery = session.createNativeQuery(
                                        "SELECT COUNT(*), COALESCE(SUM(total_return_amount), 0) FROM purchase_returns"
                                                        + purchaseWhere);
                        NativeQuery<?> pendingQuery = session.createNativeQuery(
                                        """
                                                        SELECT
                                                                (SELECT COUNT(*) FROM sales_returns WHERE approval_status = 'PENDING')
                                                                +
                                                                (SELECT COUNT(*) FROM purchase_returns WHERE approval_status = 'PENDING')
                                                        """);

                        if (fromDate != null) {
                                salesQuery.setParameter("fromDate", LocalDateTime.of(fromDate, LocalTime.MIN));
                                purchaseQuery.setParameter("fromDate", LocalDateTime.of(fromDate, LocalTime.MIN));
                        }
                        if (toDate != null) {
                                salesQuery.setParameter("toDate", LocalDateTime.of(toDate, LocalTime.MAX));
                                purchaseQuery.setParameter("toDate", LocalDateTime.of(toDate, LocalTime.MAX));
                        }

                        Object[] sales = (Object[]) salesQuery.uniqueResult();
                        Object[] purchases = (Object[]) purchaseQuery.uniqueResult();
                        Number pending = (Number) pendingQuery.uniqueResult();

                        return Map.ofEntries(
                                        Map.entry("salesReturns", String.valueOf(((Number) sales[0]).longValue())),
                                        Map.entry("purchaseReturns",
                                                        String.valueOf(((Number) purchases[0]).longValue())),
                                        Map.entry("refundAmount", toDecimal(sales[2]).toPlainString()),
                                        Map.entry("salesReturnAmount", toDecimal(sales[1]).toPlainString()),
                                        Map.entry("purchaseReturnAmount", toDecimal(purchases[1]).toPlainString()),
                                        Map.entry("pendingApprovals",
                                                        String.valueOf(pending == null ? 0 : pending.longValue())));
                }
        }

        @Override
        public List<String> permissionCodes() {
                try (Session session = HibernateUtil.sessionFactory().openSession()) {
                        List<?> rows = session.createNativeQuery("""
                                        SELECT code
                                        FROM permissions
                                        ORDER BY module, action, code
                                        """)
                                        .list();
                        List<String> codes = new ArrayList<>();
                        for (Object row : rows) {
                                String code = Objects.toString(row, "").trim().toLowerCase(Locale.ROOT);
                                if (!code.isBlank()) {
                                        codes.add(code);
                                }
                        }
                        return codes;
                }
        }
}
