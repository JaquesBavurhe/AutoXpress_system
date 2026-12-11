package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.DashboardRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class DashboardController {

    @Autowired
    private DashboardRepository dashboardRepository;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", user);
        model.addAttribute("stats", dashboardRepository.getStats());
        model.addAttribute("recentSales", dashboardRepository.recentSales());
        model.addAttribute("active", "dashboard");
        return "dashboard";
    }

    // JSON endpoint that dashboard.js calls with fetch()
    @GetMapping("/api/dashboard/charts")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> charts(HttpSession session) {
        if (session.getAttribute("user") == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(dashboardRepository.getChartData());
    }
}