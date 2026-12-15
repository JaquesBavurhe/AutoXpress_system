package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.CustomerRepository;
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
public class CustomersController {

    private static final List<String> TYPES = List.of("Individual", "Organization");

    @Autowired
    private CustomerRepository customerRepository;

    private static String clean(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    @GetMapping("/customers")
    public String list(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        model.addAttribute("user", user);
        model.addAttribute("customers", customerRepository.findAll());
        model.addAttribute("types", TYPES);
        model.addAttribute("active", "customers");
        return "customers";
    }

    @PostMapping("/customers")
    public String add(@RequestParam String name,
                      @RequestParam String customerType,
                      @RequestParam(required = false) String phone,
                      @RequestParam(required = false) String address,
                      HttpSession session, RedirectAttributes ra) {
        if (session.getAttribute("user") == null) return "redirect:/login";
        name = name == null ? "" : name.trim();
        if (name.isEmpty() || name.length() > 100 || !TYPES.contains(customerType)) {
            ra.addFlashAttribute("error", "Enter a name (up to 100 characters) and choose Individual or Organization.");
            return "redirect:/customers";
        }
        customerRepository.create(name, customerType, clean(phone), clean(address));
        ra.addFlashAttribute("success", "Customer added.");
        return "redirect:/customers";
    }

    @PostMapping("/customers/{id}/edit")
    public String edit(@PathVariable int id,
                       @RequestParam String name,
                       @RequestParam String customerType,
                       @RequestParam(required = false) String phone,
                       @RequestParam(required = false) String address,
                       HttpSession session, RedirectAttributes ra) {
        if (session.getAttribute("user") == null) return "redirect:/login";

        name = name.trim();
        if (name.isEmpty() || !TYPES.contains(customerType)) {
            ra.addFlashAttribute("error", "Enter a name and choose Individual or Organization.");
            return "redirect:/customers";
        }

        customerRepository.update(id, name, customerType, clean(phone), clean(address));
        ra.addFlashAttribute("success", "Customer updated.");
        return "redirect:/customers";
    }

    // Only Admins may delete
    @PostMapping("/customers/{id}/delete")
    public String delete(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";
        if (!"Admin".equals(user.getRole())) return "redirect:/customers";

        try {
            customerRepository.delete(id);
            ra.addFlashAttribute("success", "Customer deleted.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "This customer has sales or clinic jobs and cannot be deleted.");
        }
        return "redirect:/customers";
    }
}
