package com.autoxpress.autoxpress.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class SupplierRepository {

    @Autowired
    private JdbcTemplate jdbc;

    // Each supplier plus how many stock batches came from them
    public List<Map<String, Object>> findAll() {
        return jdbc.queryForList(
                "SELECT s.supplier_id, s.name, s.country, s.phone, COUNT(b.batch_id) AS batches " +
                        "FROM supplier s " +
                        "LEFT JOIN stock_batch b ON b.supplier_id = s.supplier_id " +
                        "GROUP BY s.supplier_id, s.name, s.country, s.phone " +
                        "ORDER BY s.name");
    }

    public void add(String name, String country, String phone) {
        jdbc.update("INSERT INTO supplier (name, country, phone) VALUES (?, ?, ?)",
                name, country, phone);
    }

    public void update(int id, String name, String country, String phone) {
        jdbc.update("UPDATE supplier SET name = ?, country = ?, phone = ? WHERE supplier_id = ?",
                name, country, phone, id);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM supplier WHERE supplier_id = ?", id);
    }
}