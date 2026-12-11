package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.ProductRepository;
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
public class ProductsController {

    private static final List<String> CATEGORIES = List.of("Tire", "Spare Part");
    private static final List<String> CONDITIONS = List.of("New", "Used");

    @Autowired
    private ProductRepository productRepository;

    private User currentAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return (user != null && "Admin".equals(user.getRole())) ? user : null;
    }

    @GetMapping("/products")
    public String list(HttpSession session, Model model) {
        User admin = currentAdmin(session);
        if (admin == null) return "redirect:/dashboard";

        model.addAttribute("user", admin);
        model.addAttribute("products", productRepository.findAll());
        model.addAttribute("categories", CATEGORIES);
        model.addAttribute("conditions", CONDITIONS);
        model.addAttribute("active", "products");
        return "products";
    }

    @PostMapping("/products/add")
    public String add(@RequestParam String name,
                      @RequestParam(required = false) String brand,
                      @RequestParam String category,
                      @RequestParam String condition,
                      HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        name = name.trim();
        brand = (brand == null || brand.isBlank()) ? null : brand.trim();

        if (name.isEmpty() || !CATEGORIES.contains(category) || !CONDITIONS.contains(condition)) {
            ra.addFlashAttribute("error", "Enter a product name and choose a valid category and condition.");
            return "redirect:/products";
        }

        productRepository.add(name, brand, category, condition);
        ra.addFlashAttribute("success", "Product '" + name + "' was added.");
        return "redirect:/products";
    }

    @PostMapping("/products/{id}/edit")
    public String edit(@PathVariable int id,
                       @RequestParam String name,
                       @RequestParam(required = false) String brand,
                       @RequestParam String category,
                       @RequestParam String condition,
                       HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        name = name.trim();
        brand = (brand == null || brand.isBlank()) ? null : brand.trim();

        if (name.isEmpty() || !CATEGORIES.contains(category) || !CONDITIONS.contains(condition)) {
            ra.addFlashAttribute("error", "Enter a product name and choose a valid category and condition.");
            return "redirect:/products";
        }

        productRepository.update(id, name, brand, category, condition);
        ra.addFlashAttribute("success", "Product updated.");
        return "redirect:/products";
    }

    @PostMapping("/products/{id}/delete")
    public String delete(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        try {
            productRepository.delete(id);
            ra.addFlashAttribute("success", "Product deleted.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "This product has stock batches and cannot be deleted.");
        }
        return "redirect:/products";
    }
}