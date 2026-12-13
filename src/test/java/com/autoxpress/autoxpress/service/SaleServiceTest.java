package com.autoxpress.autoxpress.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Each test runs inside a transaction that is rolled back at the end,
// so these tests leave your database exactly as they found it.
@SpringBootTest
@Transactional
class SaleServiceTest {

    @Autowired
    private SaleService saleService;

    @Autowired
    private JdbcTemplate jdbc;

    private int userId;
    private int supplierId;
    private int productId;
    private int batchA;          // 10 units, resale price 150,000
    private int batchB;          // 2 units, resale price 80,000
    private int customerId;
    private final List<Integer> customerIds = new ArrayList<>();

    // ---------- Fixtures: a small private set of data for every test ----------

    private int insert(String table, String keyColumn, Map<String, Object> values) {
        return new SimpleJdbcInsert(jdbc)
                .withTableName(table)
                .usingColumns(values.keySet().toArray(new String[0]))   // insert only the columns given
                .usingGeneratedKeyColumns(keyColumn)
                .executeAndReturnKey(values)
                .intValue();
    }

    @BeforeEach
    void createFixtures() {
        userId = insert("users", "user_id", Map.of(
                "username", "test-" + System.nanoTime(),
                "password_hash", "not-a-real-hash",
                "full_name", "Test User",
                "role", "Attendant"));

        supplierId = insert("supplier", "supplier_id", Map.of(
                "name", "Test Supplier", "country", "Japan"));

        productId = insert("product", "product_id", Map.of(
                "name", "Test Tire", "category", "Tire", "item_condition", "New"));

        batchA = insert("stock_batch", "batch_id", Map.of(
                "product_id", productId, "supplier_id", supplierId,
                "quantity", 10, "quantity_remaining", 10,
                "unit_cost", new BigDecimal("100000"),
                "resale_price", new BigDecimal("150000"),
                "date_imported", Date.valueOf(LocalDate.now())));

        batchB = insert("stock_batch", "batch_id", Map.of(
                "product_id", productId, "supplier_id", supplierId,
                "quantity", 2, "quantity_remaining", 2,
                "unit_cost", new BigDecimal("50000"),
                "resale_price", new BigDecimal("80000"),
                "date_imported", Date.valueOf(LocalDate.now())));

        customerId = insert("customer", "customer_id", Map.of(
                "name", "Test Customer", "customer_type", "Individual"));
        customerIds.add(customerId);
    }

    // Runs after every test. Inside a rolled-back transaction it changes nothing;
    // for the one test that commits (the rollback test) it removes what was created.
    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM sale_item WHERE batch_id = ?", batchA);
        jdbc.update("DELETE FROM sale_item WHERE batch_id = ?", batchB);
        for (int id : customerIds) {
            jdbc.update("DELETE FROM payment WHERE sale_id IN (SELECT sale_id FROM sale WHERE customer_id = ?)", id);
            jdbc.update("DELETE FROM sale WHERE customer_id = ?", id);
            jdbc.update("DELETE FROM customer WHERE customer_id = ?", id);
        }
        jdbc.update("DELETE FROM stock_batch WHERE batch_id IN (?, ?)", batchA, batchB);
        jdbc.update("DELETE FROM product WHERE product_id = ?", productId);
        jdbc.update("DELETE FROM supplier WHERE supplier_id = ?", supplierId);
        jdbc.update("DELETE FROM payment WHERE sale_id IN (SELECT sale_id FROM sale WHERE user_id = ?)", userId);
        jdbc.update("DELETE FROM sale_item WHERE sale_id IN (SELECT sale_id FROM sale WHERE user_id = ?)", userId);
        jdbc.update("DELETE FROM sale WHERE user_id = ?", userId);
        jdbc.update("DELETE FROM users WHERE user_id = ?", userId);
    }

    // ---------- Small helpers to read the database ----------

    private int stockLeft(int batchId) {
        return jdbc.queryForObject(
                "SELECT quantity_remaining FROM stock_batch WHERE batch_id = ?", Integer.class, batchId);
    }

    private BigDecimal totalOf(int saleId) {
        return jdbc.queryForObject(
                "SELECT total_amount FROM sale WHERE sale_id = ?", BigDecimal.class, saleId);
    }

    private BigDecimal paidOn(int saleId) {
        return jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM payment WHERE sale_id = ?", BigDecimal.class, saleId);
    }

    private int deferredSale(int quantity) {
        return saleService.createSale("Test Customer", "Individual", null, null, userId, "Deferred",
                LocalDate.now().plusDays(30), List.of(batchA), List.of(quantity));
    }

    // ================= Making a sale =================

    @Test
    void validCashSaleReducesStockAndSavesTheTotal() {
        int saleId = saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                List.of(batchA), List.of(3));

        assertThat(stockLeft(batchA)).isEqualTo(7);
        assertThat(totalOf(saleId)).isEqualByComparingTo("450000");   // 3 x 150,000
    }

    @Test
    void saleWithSeveralItemsAddsUpTheTotal() {
        int saleId = saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                List.of(batchA, batchB), List.of(2, 1));

        assertThat(totalOf(saleId)).isEqualByComparingTo("380000");   // 300,000 + 80,000
        assertThat(stockLeft(batchA)).isEqualTo(8);
        assertThat(stockLeft(batchB)).isEqualTo(1);
    }

    @Test
    void oldSalesKeepTheirPriceWhenTheBatchPriceChanges() {
        int saleId = saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                List.of(batchA), List.of(1));

        jdbc.update("UPDATE stock_batch SET resale_price = 999999 WHERE batch_id = ?", batchA);

        BigDecimal savedPrice = jdbc.queryForObject(
                "SELECT unit_price FROM sale_item WHERE sale_id = ?", BigDecimal.class, saleId);
        assertThat(savedPrice).isEqualByComparingTo("150000");
        assertThat(totalOf(saleId)).isEqualByComparingTo("150000");
    }

    @Test
    void cannotSellMoreThanTheStockLeft() {
        IllegalStateException error = assertThrows(IllegalStateException.class, () ->
                saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                        List.of(batchB), List.of(3)));              // batch B only has 2

        assertThat(error.getMessage()).contains("Not enough stock");
    }

    @Test
    void emptyCartIsRefused() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                        List.of(), List.of()));
    }

    @Test
    void zeroQuantityIsRefused() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                        List.of(batchA), List.of(0)));
    }

    @Test
    void unknownPaymentTypeIsRefused() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.createSale("Test Customer", "Individual", null, null, userId, "Credit", null,
                        List.of(batchA), List.of(1)));
    }

    @Test
    void unknownCustomerIsRefused() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.createSale("", "Individual", null, null, userId, "Cash", null,
                        List.of(batchA), List.of(1)));
    }

    // ================= Deferred sales =================

    @Test
    void deferredSaleNeedsADueDateOfTodayOrLater() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.createSale("Test Customer", "Individual", null, null, userId, "Deferred", null,
                        List.of(batchA), List.of(1)));                          // no due date

        assertThrows(IllegalArgumentException.class, () ->
                saleService.createSale("Test Customer", "Individual", null, null, userId, "Deferred", LocalDate.now().minusDays(1),
                        List.of(batchA), List.of(1)));                          // due date in the past
    }

    @Test
    void deferredSaleToWalkInIsRefused() {
        int walkIn = insert("customer", "customer_id", Map.of(
                "name", "Walk-in Customer", "customer_type", "Individual"));
        customerIds.add(walkIn);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
                saleService.createSale("Walk-in Customer", "Individual", null, null, userId, "Deferred", LocalDate.now().plusDays(10),
                        List.of(batchA), List.of(1)));

        assertThat(error.getMessage()).contains("registered customer");
    }

    @Test
    void deferredSaleToRegisteredCustomerIsSaved() {
        int saleId = deferredSale(3);

        assertThat(totalOf(saleId)).isEqualByComparingTo("450000");
        assertThat(stockLeft(batchA)).isEqualTo(7);
        assertThat(paidOn(saleId)).isEqualByComparingTo("0");           // nothing paid yet
    }

    // ================= Payments =================

    @Test
    void paymentIsRecordedAgainstADeferredSale() {
        int saleId = deferredSale(3);                                   // owes 450,000

        saleService.recordPayment(saleId, userId, new BigDecimal("200000"));

        assertThat(paidOn(saleId)).isEqualByComparingTo("200000");
    }

    @Test
    void paymentAboveTheBalanceIsRefused() {
        int saleId = deferredSale(3);                                   // owes 450,000

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
                saleService.recordPayment(saleId, userId, new BigDecimal("450001")));

        assertThat(error.getMessage()).contains("more than the balance");
    }

    @Test
    void zeroPaymentIsRefused() {
        int saleId = deferredSale(1);

        assertThrows(IllegalArgumentException.class, () ->
                saleService.recordPayment(saleId, userId, BigDecimal.ZERO));
    }

    @Test
    void cashSalesDoNotTakePayments() {
        int saleId = saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                List.of(batchA), List.of(1));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
                saleService.recordPayment(saleId, userId, new BigDecimal("1000")));

        assertThat(error.getMessage()).contains("Only deferred sales");
    }

    @Test
    void paymentOnAnUnknownSaleIsRefused() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.recordPayment(-1, userId, new BigDecimal("1000")));
    }

    @Test
    void settledSaleTakesNoMorePayments() {
        int saleId = deferredSale(1);                                   // owes 150,000
        saleService.recordPayment(saleId, userId, new BigDecimal("150000"));

        assertThrows(IllegalArgumentException.class, () ->
                saleService.recordPayment(saleId, userId, new BigDecimal("1")));
    }

    // ================= The transaction itself =================

    // This test must NOT run inside the test's own transaction, otherwise we could not
    // see the service's rollback. NOT_SUPPORTED turns the test transaction off here;
    // @AfterEach removes the fixtures afterwards.
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failedSaleRollsBackEverything() {
        // Line 1 is fine (1 unit of batch A). Line 2 wants 3 units but batch B has only 2.
        assertThrows(IllegalStateException.class, () ->
                saleService.createSale("Test Customer", "Individual", null, null, userId, "Cash", null,
                        List.of(batchA, batchB), List.of(1, 3)));

        assertThat(stockLeft(batchA)).isEqualTo(10);      // line 1 was undone
        assertThat(stockLeft(batchB)).isEqualTo(2);

        Integer salesSaved = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sale WHERE customer_id = ?", Integer.class, customerId);
        assertThat(salesSaved).isZero();                  // no half-finished sale left behind
    }
}
