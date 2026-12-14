package com.autoxpress.autoxpress.repository;

import com.autoxpress.autoxpress.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class UserRepository {
    //this
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public User login(String username, String password) {
        String sql = "SELECT user_id, username, full_name, role, password_hash " +
                "FROM users WHERE username = ? AND active = 1";

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, username);
        if (rows.isEmpty()) {
            return null;
        }

        Map<String, Object> row = rows.get(0);
        if (!passwordEncoder.matches(password, (String) row.get("password_hash"))) {
            return null;
        }

        return new User(
                ((Number) row.get("user_id")).intValue(),
                (String) row.get("username"),
                (String) row.get("full_name"),
                (String) row.get("role"));
    }

    public List<Map<String, Object>> findAll() {
        return jdbcTemplate.queryForList(
                "SELECT user_id, username, full_name, role, " +
                        "CASE WHEN active = 1 THEN 'Active' ELSE 'Inactive' END AS status " +
                        "FROM users ORDER BY full_name");
    }

    public void createUser(String username, String rawPassword, String fullName, String role) {
        jdbcTemplate.update(
                "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, ?)",
                username, passwordEncoder.encode(rawPassword), fullName, role);
    }

    public void resetPassword(int userId, String newPassword) {
        jdbcTemplate.update("UPDATE users SET password_hash = ? WHERE user_id = ?",
                passwordEncoder.encode(newPassword), userId);
    }

    public void setActive(int userId, boolean active) {
        jdbcTemplate.update("UPDATE users SET active = ? WHERE user_id = ?",
                active ? 1 : 0, userId);
    }
}