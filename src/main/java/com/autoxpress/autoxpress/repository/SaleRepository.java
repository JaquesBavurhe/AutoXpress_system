package com.autoxpress.autoxpress.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;

import java.util.List;
import java.util.Map;

@Repository
public class SaleRepository {

    @Autowired
    private JdbcTemplate jdbc;

    // Every sale with what has been paid, what is still owed, and a status
    public List<Map<String, Object>> findAll() {
        return jdbc.queryForList(
                "SELECT s.sale_id, " +
                        "       DATE_FORMAT(s.sale_date, '%d %b %Y, %h:%i %p') AS sold_at, " +
                        "       c.name AS customer, u.full_name AS served_by, " +
                        "       s.payment_type, s.total_amount, " +
                        "       IF(s.payment_type = 'Cash', s.total_amount, COALESCE(p.paid, 0)) AS paid, " +
                        "       IF(s.payment_type = 'Cash', 0, s.total_amount - COALESCE(p.paid, 0)) AS balance, " +
                        "       DATE_FORMAT(s.due_date, '%d %b %Y') AS due, " +
                        "       CASE " +
                        "         WHEN s.payment_type = 'Cash' THEN 'Paid' " +
                        "         WHEN s.total_amount - COALESCE(p.paid, 0) <= 0 THEN 'Paid' " +
                        "         WHEN s.due_date < CURDATE() THEN 'Overdue' " +
                        "         WHEN COALESCE(p.paid, 0) > 0 THEN 'Partial' " +
                        "         ELSE 'Unpaid' END AS status " +
                        "FROM sale s " +
                        "JOIN customer c ON c.customer_id = s.customer_id " +
                        "JOIN users u ON u.user_id = s.user_id " +
                        "LEFT JOIN (SELECT sale_id, SUM(amount) AS paid FROM payment GROUP BY sale_id) p " +
                        "       ON p.sale_id = s.sale_id " +
                        "ORDER BY s.sale_date DESC, s.sale_id DESC");
    }

    // Batches that still have stock, oldest first so older stock gets sold first
    public List<Map<String, Object>> availableBatches() {
        return jdbc.queryForList(
                "SELECT b.batch_id, p.name AS product, p.item_condition, COALESCE(sp.country, 'Unknown') AS country, " +
                        "       b.quantity_remaining, b.resale_price " +
                        "FROM stock_batch b " +
                        "JOIN product p ON p.product_id = b.product_id " +
                        "LEFT JOIN supplier sp ON sp.supplier_id = b.supplier_id " +
                        "WHERE b.quantity_remaining > 0 " +
                        "ORDER BY p.name, b.date_imported, b.batch_id");
    }

    // One sale's header details (null if it doesn't exist)
    public Map<String, Object> findSale(int saleId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT s.sale_id, DATE_FORMAT(s.sale_date, '%d %b %Y, %h:%i %p') AS sold_at, " +
                        "       c.name AS customer, c.customer_type, c.phone, u.full_name AS served_by, " +
                        "       s.payment_type, s.total_amount, DATE_FORMAT(s.due_date, '%d %b %Y') AS due " +
                        "FROM sale s " +
                        "JOIN customer c ON c.customer_id = s.customer_id " +
                        "JOIN users u ON u.user_id = s.user_id " +
                        "WHERE s.sale_id = ?", saleId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<Map<String, Object>> findItems(int saleId) {
        return jdbc.queryForList(
                "SELECT p.name AS product, p.item_condition, si.quantity, si.unit_price, " +
                        "       si.quantity * si.unit_price AS line_total " +
                        "FROM sale_item si " +
                        "JOIN stock_batch b ON b.batch_id = si.batch_id " +
                        "JOIN product p ON p.product_id = b.product_id " +
                        "WHERE si.sale_id = ? ORDER BY si.sale_item_id", saleId);
    }

    public List<Map<String, Object>> findPayments(int saleId) {
        return jdbc.queryForList(
                "SELECT DATE_FORMAT(py.payment_date, '%d %b %Y, %h:%i %p') AS paid_at, " +
                        "       py.amount, u.full_name AS received_by " +
                        "FROM payment py JOIN users u ON u.user_id = py.user_id " +
                        "WHERE py.sale_id = ? ORDER BY py.payment_date, py.payment_id", saleId);
    }

    public BigDecimal totalPaid(int saleId) {
        return jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM payment WHERE sale_id = ?",
                BigDecimal.class, saleId);
    }

}
