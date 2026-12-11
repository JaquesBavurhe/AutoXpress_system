package com.autoxpress.autoxpress.repository;

import java.sql.Date;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;



@Repository
public class DashboardRepository {

    @Autowired
    private JdbcTemplate jdbc;

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();



        stats.put("totalProducts", jdbc.queryForObject(
                "SELECT COUNT(*) FROM product", Long.class));

        stats.put("unitsInStock", jdbc.queryForObject(
                "SELECT COALESCE(SUM(quantity_remaining), 0) FROM stock_batch", Long.class));

        stats.put("todaySales", jdbc.queryForObject(
                "SELECT COALESCE(SUM(total_amount), 0) FROM sale WHERE DATE(sale_date) = CURDATE()",
                BigDecimal.class));

        stats.put("outstandingDebt", jdbc.queryForObject(
                "SELECT COALESCE(SUM(s.total_amount - COALESCE(p.paid, 0)), 0) " +
                        "FROM sale s " +
                        "LEFT JOIN (SELECT sale_id, SUM(amount) AS paid FROM payment GROUP BY sale_id) p " +
                        "  ON p.sale_id = s.sale_id " +
                        "WHERE s.payment_type = 'Deferred'",
                BigDecimal.class));

        stats.put("pendingJobs", jdbc.queryForObject(
                "SELECT COUNT(*) FROM clinic_job WHERE status = 'Pending'", Long.class));

        stats.put("lowStock", jdbc.queryForObject(
                "SELECT COUNT(*) FROM (SELECT product_id FROM stock_batch " +
                        "GROUP BY product_id HAVING SUM(quantity_remaining) <= 5) t", Long.class));

        return stats;
    }

    // Data for the two charts (last 6 months, oldest first)
    public Map<String, Object> getChartData() {
        List<String> labels = new ArrayList<>();
        List<BigDecimal> sales = new ArrayList<>();
        List<BigDecimal> clinic = new ArrayList<>();

        YearMonth thisMonth = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = thisMonth.minusMonths(i);
            Date from = Date.valueOf(ym.atDay(1));
            Date to = Date.valueOf(ym.plusMonths(1).atDay(1));

            labels.add(ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            sales.add(jdbc.queryForObject(
                    "SELECT COALESCE(SUM(total_amount), 0) FROM sale " +
                            "WHERE sale_date >= ? AND sale_date < ?",
                    BigDecimal.class, from, to));
            clinic.add(jdbc.queryForObject(
                    "SELECT COALESCE(SUM(price), 0) FROM clinic_job " +
                            "WHERE status = 'Done' AND job_date >= ? AND job_date < ?",
                    BigDecimal.class, from, to));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("labels", labels);
        data.put("sales", sales);
        data.put("clinic", clinic);
        data.put("cash", jdbc.queryForObject(
                "SELECT COALESCE(SUM(total_amount), 0) FROM sale WHERE payment_type = 'Cash'",
                BigDecimal.class));
        data.put("deferred", jdbc.queryForObject(
                "SELECT COALESCE(SUM(total_amount), 0) FROM sale WHERE payment_type = 'Deferred'",
                BigDecimal.class));
        return data;
    }

    // Latest 5 sales for the "Recent Sales" card
    public List<Map<String, Object>> recentSales() {
        return jdbc.queryForList(
                "SELECT c.name, s.payment_type, s.total_amount, " +
                        "       DATE_FORMAT(s.sale_date, '%d %b %Y, %h:%i %p') AS sale_time " +
                        "FROM sale s JOIN customer c ON c.customer_id = s.customer_id " +
                        "ORDER BY s.sale_date DESC LIMIT 5");
    }
}
