package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.SupplierRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class SuppliersController {

    private static final List<String> COUNTRIES =
            List.of("Italy", "Germany", "Japan", "Kenya", "China");

    @Autowired
    private SupplierRepository supplierRepository;

    private User currentAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return (user != null && "Admin".equals(user.getRole())) ? user : null;
    }

    @GetMapping("/suppliers")
    public String list(HttpSession session, Model model) {
        User admin = currentAdmin(session);
        if (admin == null) return "redirect:/dashboard";

        model.addAttribute("user", admin);
        model.addAttribute("suppliers", supplierRepository.findAll());
        model.addAttribute("countries", COUNTRIES);
        model.addAttribute("active", "suppliers");
        return "suppliers";
    }

    @PostMapping("/suppliers/add")
    public String add(@RequestParam String name,
                      @RequestParam String country,
                      @RequestParam(required = false) String phone,
                      HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        name = name.trim();
        phone = (phone == null || phone.isBlank()) ? null : phone.trim();

        if (name.isEmpty() || !COUNTRIES.contains(country)) {
            ra.addFlashAttribute("error", "Enter a supplier name and choose a valid country.");
            return "redirect:/suppliers";
        }

        supplierRepository.add(name, country, phone);
        ra.addFlashAttribute("success", "Supplier '" + name + "' was added.");
        return "redirect:/suppliers";
    }

    @PostMapping("/suppliers/{id}/edit")
    public String edit(@PathVariable int id,
                       @RequestParam String name,
                       @RequestParam String country,
                       @RequestParam(required = false) String phone,
                       HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        name = name.trim();
        phone = (phone == null || phone.isBlank()) ? null : phone.trim();

        if (name.isEmpty() || !COUNTRIES.contains(country)) {
            ra.addFlashAttribute("error", "Enter a supplier name and choose a valid country.");
            return "redirect:/suppliers";
        }

        supplierRepository.update(id, name, country, phone);
        ra.addFlashAttribute("success", "Supplier updated.");
        return "redirect:/suppliers";
    }

    @PostMapping("/suppliers/{id}/delete")
    public String delete(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        try {
            supplierRepository.delete(id);
            ra.addFlashAttribute("success", "Supplier deleted.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "This supplier has stock batches and cannot be deleted.");
        }
        return "redirect:/suppliers";
    }
}