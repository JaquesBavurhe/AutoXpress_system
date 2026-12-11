package com.autoxpress.autoxpress.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class StockRepository {

    @Autowired
    private JdbcTemplate jdbc;

    // All batches, newest first, with the profit per unit worked out in SQL
    public List<Map<String, Object>> findAll() {
        return jdbc.queryForList(
                "SELECT b.batch_id, p.name AS product, p.category, p.item_condition, " +
                        "       s.name AS supplier, s.country, " +
                        "       b.quantity, b.quantity_remaining, b.unit_cost, b.resale_price, " +
                        "       (b.resale_price - b.unit_cost) AS margin, " +
                        "       DATE_FORMAT(b.date_imported, '%d %b %Y') AS imported " +
                        "FROM stock_batch b " +
                        "JOIN product p ON p.product_id = b.product_id " +
                        "JOIN supplier s ON s.supplier_id = b.supplier_id " +
                        "ORDER BY b.date_imported DESC, b.batch_id DESC");
    }

    // Totals for the three cards at the top of the page
    public Map<String, Object> summary() {
        return jdbc.queryForMap(
                "SELECT COALESCE(SUM(quantity_remaining), 0) AS units, " +
                        "       COALESCE(SUM(quantity_remaining * unit_cost), 0) AS cost_value, " +
                        "       COALESCE(SUM(quantity_remaining * resale_price), 0) AS resale_value " +
                        "FROM stock_batch");
    }

    // A new batch starts with quantity_remaining = quantity
    public void add(int productId, int supplierId, int quantity,
                    BigDecimal unitCost, BigDecimal resalePrice, LocalDate dateImported) {
        jdbc.update(
                "INSERT INTO stock_batch (product_id, supplier_id, quantity, quantity_remaining, " +
                        "                         unit_cost, resale_price, date_imported) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)",
                productId, supplierId, quantity, quantity,
                unitCost, resalePrice, Date.valueOf(dateImported));
    }

    // Returns 0 if the new price would be below the unit cost
    public int updateResalePrice(int batchId, BigDecimal resalePrice) {
        return jdbc.update(
                "UPDATE stock_batch SET resale_price = ? WHERE batch_id = ? AND ? >= unit_cost",
                resalePrice, batchId, resalePrice);
    }

    // Only a batch nothing has been sold from can be deleted (returns 0 otherwise)
    public int deleteUntouched(int batchId) {
        return jdbc.update(
                "DELETE FROM stock_batch WHERE batch_id = ? AND quantity_remaining = quantity",
                batchId);
    }
}