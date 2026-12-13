package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.CustomerRepository;
import com.autoxpress.autoxpress.repository.SaleRepository;
import com.autoxpress.autoxpress.service.SaleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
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
import java.util.List;
import java.util.Map;

@Controller
public class SalesController {

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private SaleService saleService;

    @GetMapping("/sales")
    public String list(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        model.addAttribute("user", user);
        model.addAttribute("sales", saleRepository.findAll());
        model.addAttribute("active", "sales");
        return "sales";
    }

    @GetMapping("/sales/new")
    public String newSale(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        model.addAttribute("user", user);
        model.addAttribute("customers", customerRepository.findAll());
        model.addAttribute("batches", saleRepository.availableBatches());
        model.addAttribute("active", "sales");
        return "sales-new";
    }

    @PostMapping("/sales/new")
    public String save(@RequestParam String customerName,
                       @RequestParam(required = false) String customerType,
                       @RequestParam(required = false) String customerPhone,
                       @RequestParam(required = false) String customerAddress,
                       @RequestParam String paymentType,
                       @RequestParam(required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
                       @RequestParam(required = false) List<Integer> batchId,
                       @RequestParam(required = false) List<Integer> quantity,
                       HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        try {
            int saleId = saleService.createSale(customerName, customerType, customerPhone, customerAddress, user.getUserId(),
                    paymentType, dueDate, batchId, quantity);
            ra.addFlashAttribute("success", "Sale #" + saleId + " was saved.");
            return "redirect:/sales";
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/sales/new";
        }
    }

    // ---------- Record a payment on a deferred sale ----------
    @PostMapping("/sales/{id}/payments")
    public String pay(@PathVariable int id,
                      @RequestParam BigDecimal amount,
                      HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        try {
            saleService.recordPayment(id, user.getUserId(), amount);
            ra.addFlashAttribute("success",
                    "Payment of UGX " + String.format("%,.0f", amount) + " recorded for sale #" + id + ".");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/sales";
    }

    // ---------- Printable receipt ----------
    @GetMapping("/sales/{id}/receipt")
    public String receipt(@PathVariable int id, HttpSession session, Model model, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        Map<String, Object> sale = saleRepository.findSale(id);
        if (sale == null) {
            ra.addFlashAttribute("error", "Sale #" + id + " was not found.");
            return "redirect:/sales";
        }

        BigDecimal total = (BigDecimal) sale.get("total_amount");
        boolean cash = "Cash".equals(sale.get("payment_type"));
        BigDecimal paid = cash ? total : saleRepository.totalPaid(id);

        model.addAttribute("sale", sale);
        model.addAttribute("items", saleRepository.findItems(id));
        model.addAttribute("payments", saleRepository.findPayments(id));
        model.addAttribute("paid", paid);
        model.addAttribute("balance", total.subtract(paid));
        return "receipt";
    }
}
