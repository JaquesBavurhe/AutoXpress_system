package com.autoxpress.autoxpress.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ProductRepository {

    @Autowired
    private JdbcTemplate jdbc;

    // Each product plus its total remaining stock and number of batches
    public List<Map<String, Object>> findAll() {
        return jdbc.queryForList(
                "SELECT p.product_id, p.name, p.brand, p.category, p.item_condition, " +
                        "       COALESCE(SUM(b.quantity_remaining), 0) AS in_stock, " +
                        "       COUNT(b.batch_id) AS batches " +
                        "FROM product p " +
                        "LEFT JOIN stock_batch b ON b.product_id = p.product_id " +
                        "GROUP BY p.product_id, p.name, p.brand, p.category, p.item_condition " +
                        "ORDER BY p.name");
    }

    public void add(String name, String brand, String category, String condition) {
        jdbc.update("INSERT INTO product (name, brand, category, item_condition) VALUES (?, ?, ?, ?)",
                name, brand, category, condition);
    }

    public void update(int id, String name, String brand, String category, String condition) {
        jdbc.update("UPDATE product SET name = ?, brand = ?, category = ?, item_condition = ? " +
                        "WHERE product_id = ?",
                name, brand, category, condition, id);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM product WHERE product_id = ?", id);
    }
}