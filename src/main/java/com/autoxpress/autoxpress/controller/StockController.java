package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.ProductRepository;
import com.autoxpress.autoxpress.repository.StockRepository;
import com.autoxpress.autoxpress.repository.SupplierRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
public class StockController {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    private User currentAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return (user != null && "Admin".equals(user.getRole())) ? user : null;
    }

    @GetMapping("/stock")
    public String list(HttpSession session, Model model) {
        User admin = currentAdmin(session);
        if (admin == null) return "redirect:/dashboard";

        model.addAttribute("user", admin);
        model.addAttribute("batches", stockRepository.findAll());
        model.addAttribute("summary", stockRepository.summary());
        model.addAttribute("products", productRepository.findAll());     // for the dropdown
        model.addAttribute("suppliers", supplierRepository.findAll());   // for the dropdown
        model.addAttribute("active", "stock");
        return "stock";
    }

    @PostMapping("/stock/add")
    public String add(@RequestParam int productId,
                      @RequestParam int supplierId,
                      @RequestParam int quantity,
                      @RequestParam BigDecimal unitCost,
                      @RequestParam BigDecimal resalePrice,
                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateImported,
                      HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        if (quantity <= 0 || unitCost.signum() <= 0 || resalePrice.signum() <= 0) {
            ra.addFlashAttribute("error", "Quantity, unit cost and resale price must be above zero.");
        } else if (resalePrice.compareTo(unitCost) < 0) {
            ra.addFlashAttribute("error", "The resale price cannot be lower than the unit cost.");
        } else if (dateImported.isAfter(LocalDate.now())) {
            ra.addFlashAttribute("error", "The import date cannot be in the future.");
        } else {
            try {
                stockRepository.add(productId, supplierId, quantity, unitCost, resalePrice, dateImported);
                ra.addFlashAttribute("success", "Batch of " + quantity + " units recorded.");
            } catch (DataIntegrityViolationException e) {
                ra.addFlashAttribute("error", "Choose a valid product and supplier.");
            }
        }
        return "redirect:/stock";
    }

    @PostMapping("/stock/{id}/price")
    public String updatePrice(@PathVariable int id,
                              @RequestParam BigDecimal resalePrice,
                              HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        if (stockRepository.updateResalePrice(id, resalePrice) == 0) {
            ra.addFlashAttribute("error", "The resale price cannot be lower than the unit cost.");
        } else {
            ra.addFlashAttribute("success", "Resale price updated.");
        }
        return "redirect:/stock";
    }

    @PostMapping("/stock/{id}/delete")
    public String delete(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        try {
            if (stockRepository.deleteUntouched(id) == 0) {
                ra.addFlashAttribute("error", "Part of this batch has already been sold, so it cannot be deleted.");
            } else {
                ra.addFlashAttribute("success", "Batch deleted.");
            }
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "This batch is used by a sale and cannot be deleted.");
        }
        return "redirect:/stock";
    }
}