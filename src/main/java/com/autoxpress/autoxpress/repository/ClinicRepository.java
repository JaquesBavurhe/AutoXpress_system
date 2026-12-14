package com.autoxpress.autoxpress.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Repository
public class ClinicRepository {

    @Autowired
    private JdbcTemplate jdbc;

    // Pending jobs first, then newest first
    public List<Map<String, Object>> findAll() {
        return jdbc.queryForList(
                "SELECT j.job_id, DATE_FORMAT(j.job_date, '%d %b %Y, %h:%i %p') AS job_time, " +
                        "       COALESCE(c.name, 'Walk-in motorist') AS customer, " +
                        "       sv.name AS service, j.price, j.status, j.notes, u.full_name AS served_by " +
                        "FROM clinic_job j " +
                        "LEFT JOIN customer c ON c.customer_id = j.customer_id " +
                        "JOIN service sv ON sv.service_id = j.service_id " +
                        "JOIN users u ON u.user_id = j.user_id " +
                        "ORDER BY (j.status = 'Pending') DESC, j.job_date DESC, j.job_id DESC");
    }

    // Numbers for the three cards at the top of the page
    public Map<String, Object> summary() {
        return jdbc.queryForMap(
                "SELECT " +
                        "  COALESCE(SUM(CASE WHEN status = 'Pending' THEN 1 ELSE 0 END), 0) AS pending, " +
                        "  COALESCE(SUM(CASE WHEN status = 'Done' AND job_date >= DATE_FORMAT(CURDATE(), '%Y-%m-01') " +
                        "                    THEN 1 ELSE 0 END), 0) AS done_month, " +
                        "  COALESCE(SUM(CASE WHEN status = 'Done' AND job_date >= DATE_FORMAT(CURDATE(), '%Y-%m-01') " +
                        "                    THEN price ELSE 0 END), 0) AS income_month " +
                        "FROM clinic_job");
    }

    public List<Map<String, Object>> services() {
        return jdbc.queryForList(
                "SELECT service_id, name, standard_price FROM service ORDER BY name");
    }

    public void addJob(String customerName, String phone, String address, int serviceId, int userId, BigDecimal price, String notes) {
        Integer customerId = null;
        if (phone != null) {
            List<Integer> matches = jdbc.queryForList(
                    "SELECT customer_id FROM customer WHERE phone = ? ORDER BY customer_id LIMIT 1", Integer.class, phone);
            if (!matches.isEmpty()) customerId = matches.get(0);
        }
        if (customerId == null) {
            jdbc.update("INSERT INTO customer (name, customer_type, phone, address) VALUES (?, 'Individual', ?, ?)",
                    customerName, phone, address);
            customerId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
        }
        jdbc.update(
                "INSERT INTO clinic_job (customer_id, service_id, user_id, price, notes) " +
                        "VALUES (?, ?, ?, ?, ?)",
                customerId, serviceId, userId, price, notes);
    }

    // Returns 0 if the job was already done (or doesn't exist)
    public int markDone(int jobId) {
        return jdbc.update(
                "UPDATE clinic_job SET status = 'Done' WHERE job_id = ? AND status = 'Pending'", jobId);
    }

    // Only a Pending job can be removed, so finished work stays on record
    public int deletePending(int jobId) {
        return jdbc.update(
                "DELETE FROM clinic_job WHERE job_id = ? AND status = 'Pending'", jobId);
    }

    public void addService(String name, BigDecimal standardPrice) {
        jdbc.update("INSERT INTO service (name, standard_price) VALUES (?, ?)", name, standardPrice);
    }
}
