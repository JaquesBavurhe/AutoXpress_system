package com.autoxpress.autoxpress.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Every test is rolled back, so no test jobs or services are left behind.
@SpringBootTest
@Transactional
class ClinicRepositoryTest {

    @Autowired
    private ClinicRepository clinicRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private int userId;
    private int serviceId;
    private int customerId;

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
        userId = insert("users", "user_id", Map.of(
                "username", "test-" + System.nanoTime(),
                "password_hash", "not-a-real-hash",
                "full_name", "Test User",
                "role", "Attendant"));
        serviceId = insert("service", "service_id", Map.of(
                "name", "Test Service", "standard_price", new BigDecimal("12000")));
        customerId = insert("customer", "customer_id", Map.of(
                "name", "Test Customer", "customer_type", "Individual"));
    }

    // ---------- Helpers ----------

    // Records a job through the repository and returns its new id
    private int addJob(Integer customer, String price) {
        if (customer == null) {
            jdbc.update("INSERT INTO clinic_job (customer_id, service_id, user_id, price, notes) VALUES (NULL, ?, ?, ?, ?)",
                    serviceId, userId, new BigDecimal(price), "test note");
        } else {
            clinicRepository.addJob("Test Customer", null, null, serviceId, userId,
                    new BigDecimal(price), "test note");
        }
        return jdbc.queryForObject(
                "SELECT MAX(job_id) FROM clinic_job WHERE user_id = ?", Integer.class, userId);
    }

    private String statusOf(int jobId) {
        return jdbc.queryForObject(
                "SELECT status FROM clinic_job WHERE job_id = ?", String.class, jobId);
    }

    private boolean jobExists(int jobId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM clinic_job WHERE job_id = ?", Integer.class, jobId);
        return count != null && count > 0;
    }

    private Map<String, Object> listRowFor(int jobId) {
        return clinicRepository.findAll().stream()
                .filter(r -> ((Number) r.get("job_id")).intValue() == jobId)
                .findFirst().orElseThrow();
    }

    private BigDecimal number(Map<String, Object> row, String key) {
        return new BigDecimal(row.get(key).toString());
    }

    // ================= Recording jobs =================

    @Test
    void newJobStartsAsPending() {
        int job = addJob(null, "10000");

        assertThat(statusOf(job)).isEqualTo("Pending");
    }

    @Test
    void walkInJobHasNoCustomerAndIsLabelledWalkIn() {
        int job = addJob(null, "10000");

        assertThat(listRowFor(job).get("customer")).isEqualTo("Walk-in motorist");
    }

    @Test
    void jobForARegisteredCustomerShowsTheirName() {
        int job = addJob(customerId, "10000");

        assertThat(listRowFor(job).get("customer")).isEqualTo("Test Customer");
    }

    // ================= Finishing and deleting jobs =================

    @Test
    void pendingJobCanBeMarkedDone() {
        int job = addJob(null, "10000");

        int changed = clinicRepository.markDone(job);

        assertThat(changed).isEqualTo(1);
        assertThat(statusOf(job)).isEqualTo("Done");
    }

    @Test
    void doneJobCannotBeMarkedDoneAgain() {
        int job = addJob(null, "10000");
        clinicRepository.markDone(job);

        assertThat(clinicRepository.markDone(job)).isZero();
    }

    @Test
    void unknownJobCannotBeMarkedDone() {
        assertThat(clinicRepository.markDone(-1)).isZero();
    }

    @Test
    void pendingJobCanBeDeleted() {
        int job = addJob(null, "10000");

        int deleted = clinicRepository.deletePending(job);

        assertThat(deleted).isEqualTo(1);
        assertThat(jobExists(job)).isFalse();
    }

    @Test
    void doneJobCannotBeDeleted() {
        int job = addJob(null, "10000");
        clinicRepository.markDone(job);

        int deleted = clinicRepository.deletePending(job);

        assertThat(deleted).isZero();
        assertThat(jobExists(job)).isTrue();             // finished work stays on record
    }

    // ================= Services and totals =================

    @Test
    void newServiceAppearsInTheServiceList() {
        String name = "Test Service " + System.nanoTime();

        clinicRepository.addService(name, new BigDecimal("12345"));

        Map<String, Object> row = clinicRepository.services().stream()
                .filter(s -> name.equals(s.get("name")))
                .findFirst().orElseThrow();
        assertThat(number(row, "standard_price")).isEqualByComparingTo("12345");
    }

    @Test
    void summaryCountsPendingJobsAndIncomeFromDoneJobs() {
        Map<String, Object> before = clinicRepository.summary();

        int first = addJob(null, "10000");
        addJob(null, "25000");                            // this one stays Pending
        clinicRepository.markDone(first);                 // only this one earns income

        Map<String, Object> after = clinicRepository.summary();
        assertThat(number(after, "pending").subtract(number(before, "pending")))
                .isEqualByComparingTo("1");
        assertThat(number(after, "done_month").subtract(number(before, "done_month")))
                .isEqualByComparingTo("1");
        assertThat(number(after, "income_month").subtract(number(before, "income_month")))
                .isEqualByComparingTo("10000");
    }
}
