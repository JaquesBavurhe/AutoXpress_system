package com.autoxpress.autoxpress.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TestController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/test")
    public String test(Model model) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM users", Integer.class);
            model.addAttribute("userCount", count);
            model.addAttribute("databaseAvailable", true);
        } catch (DataAccessException exception) {
            // Keep the page available while the database is being configured or is offline.
            model.addAttribute("databaseAvailable", false);
        }
        return "test";   // loads templates/test.html
    }
}
