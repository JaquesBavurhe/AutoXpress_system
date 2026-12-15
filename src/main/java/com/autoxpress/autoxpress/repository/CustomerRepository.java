package com.autoxpress.autoxpress.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class CustomerRepository {

    @Autowired
    private JdbcTemplate jdbc;

    // Each customer with their activity and the balance they still owe on deferred sales
    public List<Map<String, Object>> findAll() {
        return jdbc.queryForList(
                "SELECT c.customer_id, c.name, c.customer_type, c.phone, c.address, " +
                        "  CASE WHEN LOWER(TRIM(c.name)) IN ('walk-in', 'walk in', 'walk-in customer', 'walk in customer') " +
                        "       THEN TRUE ELSE FALSE END AS walk_in, " +
                        "  (SELECT COUNT(*) FROM sale s WHERE s.customer_id = c.customer_id) AS sales_count, " +
                        "  (SELECT COUNT(*) FROM clinic_job j WHERE j.customer_id = c.customer_id) AS jobs_count, " +
                        "  COALESCE((SELECT SUM(s.total_amount) FROM sale s " +
                        "            WHERE s.customer_id = c.customer_id AND s.payment_type = 'Deferred'), 0) " +
                        "  - COALESCE((SELECT SUM(p.amount) FROM payment p " +
                        "              JOIN sale s ON s.sale_id = p.sale_id " +
                        "              WHERE s.customer_id = c.customer_id), 0) AS balance " +
                        "FROM customer c ORDER BY c.name");
    }

    public void update(int id, String name, String type, String phone, String address) {
        jdbc.update("UPDATE customer SET name = ?, customer_type = ?, phone = ?, address = ? " +
                        "WHERE customer_id = ?",
                name, type, phone, address, id);
    }

    public void create(String name, String type, String phone, String address) {
        jdbc.update("INSERT INTO customer (name, customer_type, phone, address) VALUES (?, ?, ?, ?)",
                name, type, phone, address);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM customer WHERE customer_id = ?", id);
    }
}
