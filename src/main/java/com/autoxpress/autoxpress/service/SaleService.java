package com.autoxpress.autoxpress.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SaleService {

    @Autowired
    private JdbcTemplate jdbc;

    // @Transactional: if any line throws, EVERYTHING in this method is rolled back
    @Transactional
    public int createSale(String customerName, String customerType, String customerPhone, String customerAddress,
                          int userId, String paymentType, LocalDate dueDate,
                          List<Integer> batchIds, List<Integer> quantities) {

        // ---- 1. Validate the request ----
        if (batchIds == null || quantities == null
                || batchIds.isEmpty() || batchIds.size() != quantities.size()) {
            throw new IllegalArgumentException("Add at least one item to the sale.");
        }
        boolean deferred = "Deferred".equals(paymentType);
        if (!deferred && !"Cash".equals(paymentType)) {
            throw new IllegalArgumentException("Choose Cash or Deferred.");
        }

        if (customerName == null || customerName.isBlank()) throw new IllegalArgumentException("Enter the customer name.");
        customerName = customerName.trim();
        customerType = customerType == null || customerType.isBlank() ? "Individual" : customerType;
        customerPhone = customerPhone == null || customerPhone.isBlank() ? null : customerPhone.trim();
        customerAddress = customerAddress == null || customerAddress.isBlank() ? null : customerAddress.trim();
        if (deferred && "Walk-in Customer".equalsIgnoreCase(customerName)) {
            throw new IllegalArgumentException("Deferred sales are only available to a registered customer.");
        }
        List<Integer> matches = customerPhone == null ? List.of() : jdbc.queryForList(
                "SELECT customer_id FROM customer WHERE phone = ? ORDER BY customer_id LIMIT 1", Integer.class, customerPhone);
        if (matches.isEmpty() && deferred) {
            matches = jdbc.queryForList(
                    "SELECT customer_id FROM customer WHERE name = ? ORDER BY customer_id LIMIT 1",
                    Integer.class, customerName);
        }
        if (matches.isEmpty() && deferred) {
            throw new IllegalArgumentException("Deferred sales are only available to a registered customer.");
        }
        int customerId;
        if (!matches.isEmpty()) {
            customerId = matches.get(0);
        } else {
            jdbc.update("INSERT INTO customer (name, customer_type, phone, address) VALUES (?, ?, ?, ?)",
                    customerName, customerType, customerPhone, customerAddress);
            customerId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
        }

        Date due = null;
        if (deferred) {
            if (dueDate == null || dueDate.isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("Choose a due date that is today or later.");
            }
            due = Date.valueOf(dueDate);
        }

        // ---- 2. Insert the sale header ----
        SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbc)
                .withTableName("sale")
                .usingColumns("customer_id", "user_id", "payment_type", "total_amount", "due_date")
                .usingGeneratedKeyColumns("sale_id");

        Map<String, Object> row = new HashMap<>();
        row.put("customer_id", customerId);
        row.put("user_id", userId);
        row.put("payment_type", paymentType);
        row.put("total_amount", BigDecimal.ZERO);
        row.put("due_date", due);
        int saleId = insert.executeAndReturnKey(row).intValue();

        // ---- 3. Insert each item and reduce the stock ----
        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < batchIds.size(); i++) {
            int batchId = batchIds.get(i);
            int qty = quantities.get(i);

            if (qty <= 0) {
                throw new IllegalArgumentException("Quantities must be above zero.");
            }

            // The price comes from the database, never from the browser
            List<BigDecimal> prices = jdbc.queryForList(
                    "SELECT resale_price FROM stock_batch WHERE batch_id = ?", BigDecimal.class, batchId);
            if (prices.isEmpty()) {
                throw new IllegalArgumentException("An item in the cart no longer exists.");
            }
            BigDecimal price = prices.get(0);

            // Reduce stock ONLY if enough is left (prevents selling stock we don't have)
            int updated = jdbc.update(
                    "UPDATE stock_batch SET quantity_remaining = quantity_remaining - ? " +
                            "WHERE batch_id = ? AND quantity_remaining >= ?",
                    qty, batchId, qty);
            if (updated == 0) {
                throw new IllegalStateException(
                        "Not enough stock left in one of the batches. Reload the page and try again.");
            }

            jdbc.update(
                    "INSERT INTO sale_item (sale_id, batch_id, quantity, unit_price) VALUES (?, ?, ?, ?)",
                    saleId, batchId, qty, price);

            total = total.add(price.multiply(BigDecimal.valueOf(qty)));
        }

        // ---- 4. Save the total ----
        jdbc.update("UPDATE sale SET total_amount = ? WHERE sale_id = ?", total, saleId);
        return saleId;
    }

    @Transactional
    public void recordPayment(int saleId, int userId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Enter a payment above zero.");
        }
        amount = amount.setScale(2, java.math.RoundingMode.HALF_UP);

        // FOR UPDATE locks this sale row until the transaction ends, so two attendants
        // cannot record payments at the same moment and push the balance below zero
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT payment_type, total_amount FROM sale WHERE sale_id = ? FOR UPDATE", saleId);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("That sale does not exist.");
        }
        if (!"Deferred".equals(rows.get(0).get("payment_type"))) {
            throw new IllegalArgumentException("Only deferred sales take payments. Cash sales are already paid.");
        }

        BigDecimal total = (BigDecimal) rows.get(0).get("total_amount");
        BigDecimal paid = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM payment WHERE sale_id = ?",
                BigDecimal.class, saleId);
        BigDecimal balance = total.subtract(paid);

        if (amount.compareTo(balance) > 0) {
            throw new IllegalArgumentException(
                    "That is more than the balance owed (UGX " + String.format("%,.0f", balance) + ").");
        }

        jdbc.update("INSERT INTO payment (sale_id, user_id, amount) VALUES (?, ?, ?)",
                saleId, userId, amount);
    }
}
