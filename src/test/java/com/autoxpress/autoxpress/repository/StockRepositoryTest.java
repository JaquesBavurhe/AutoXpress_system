package com.autoxpress.autoxpress.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Every test is rolled back, so no test products or batches are left behind.
@SpringBootTest
@Transactional
class StockRepositoryTest {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private int supplierId;
    private int productId;

    // ---------- Fixtures ----------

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
        supplierId = insert("supplier", "supplier_id", Map.of(
                "name", "Test Supplier", "country", "Japan"));
        productId = insert("product", "product_id", Map.of(
                "name", "Test Tire", "category", "Tire", "item_condition", "New"));
    }

    // ---------- Helpers ----------

    // Records a batch through the repository and returns its new id
    private int addBatch(int quantity, String unitCost, String resalePrice) {
        stockRepository.add(productId, supplierId, quantity,
                new BigDecimal(unitCost), new BigDecimal(resalePrice), LocalDate.now());
        return jdbc.queryForObject(
                "SELECT MAX(batch_id) FROM stock_batch WHERE product_id = ?", Integer.class, productId);
    }

    private BigDecimal resalePriceOf(int batchId) {
        return jdbc.queryForObject(
                "SELECT resale_price FROM stock_batch WHERE batch_id = ?", BigDecimal.class, batchId);
    }

    private boolean batchExists(int batchId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_batch WHERE batch_id = ?", Integer.class, batchId);
        return count != null && count > 0;
    }

    private BigDecimal number(Map<String, Object> row, String key) {
        return new BigDecimal(row.get(key).toString());
    }

    // ================= Recording a batch =================

    @Test
    void newBatchStartsWithFullStock() {
        int batch = addBatch(10, "100000", "150000");

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT quantity, quantity_remaining FROM stock_batch WHERE batch_id = ?", batch);

        assertThat(row.get("quantity")).isEqualTo(10);
        assertThat(row.get("quantity_remaining")).isEqualTo(10);
    }

    @Test
    void stockListShowsTheProfitPerUnit() {
        int batch = addBatch(10, "100000", "150000");

        Map<String, Object> row = stockRepository.findAll().stream()
                .filter(r -> ((Number) r.get("batch_id")).intValue() == batch)
                .findFirst().orElseThrow();

        assertThat(number(row, "margin")).isEqualByComparingTo("50000");   // 150,000 - 100,000
        assertThat(((Number) row.get("quantity_remaining")).intValue()).isEqualTo(10);
    }

    @Test
    void summaryChangesByTheValueOfANewBatch() {
        Map<String, Object> before = stockRepository.summary();

        addBatch(10, "100000", "150000");

        Map<String, Object> after = stockRepository.summary();
        assertThat(number(after, "units").subtract(number(before, "units")))
                .isEqualByComparingTo("10");
        assertThat(number(after, "cost_value").subtract(number(before, "cost_value")))
                .isEqualByComparingTo("1000000");                           // 10 x 100,000
        assertThat(number(after, "resale_value").subtract(number(before, "resale_value")))
                .isEqualByComparingTo("1500000");                           // 10 x 150,000
    }

    // ================= Changing a resale price =================

    @Test
    void priceAboveTheCostIsAccepted() {
        int batch = addBatch(10, "100000", "150000");

        int changed = stockRepository.updateResalePrice(batch, new BigDecimal("200000"));

        assertThat(changed).isEqualTo(1);
        assertThat(resalePriceOf(batch)).isEqualByComparingTo("200000");
    }

    @Test
    void priceEqualToTheCostIsAccepted() {
        int batch = addBatch(10, "100000", "150000");

        int changed = stockRepository.updateResalePrice(batch, new BigDecimal("100000"));

        assertThat(changed).isEqualTo(1);
        assertThat(resalePriceOf(batch)).isEqualByComparingTo("100000");
    }

    @Test
    void priceBelowTheCostIsRefusedAndTheOldPriceStays() {
        int batch = addBatch(10, "100000", "150000");

        int changed = stockRepository.updateResalePrice(batch, new BigDecimal("99999"));

        assertThat(changed).isZero();
        assertThat(resalePriceOf(batch)).isEqualByComparingTo("150000");
    }

    // ================= Deleting a batch =================

    @Test
    void untouchedBatchCanBeDeleted() {
        int batch = addBatch(10, "100000", "150000");

        int deleted = stockRepository.deleteUntouched(batch);

        assertThat(deleted).isEqualTo(1);
        assertThat(batchExists(batch)).isFalse();
    }

    @Test
    void batchThatHasSoldStockCannotBeDeleted() {
        int batch = addBatch(10, "100000", "150000");
        // Pretend one unit was sold: this is exactly what a sale does to the batch
        jdbc.update("UPDATE stock_batch SET quantity_remaining = quantity_remaining - 1 WHERE batch_id = ?", batch);

        int deleted = stockRepository.deleteUntouched(batch);

        assertThat(deleted).isZero();
        assertThat(batchExists(batch)).isTrue();
    }
}