package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.ClinicRepository;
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

import java.math.BigDecimal;

@Controller
public class ClinicController {

    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000000");

    @Autowired
    private ClinicRepository clinicRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @GetMapping("/clinic")
    public String list(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        model.addAttribute("user", user);
        model.addAttribute("jobs", clinicRepository.findAll());
        model.addAttribute("summary", clinicRepository.summary());
        model.addAttribute("services", clinicRepository.services());
        model.addAttribute("customers", customerRepository.findAll());
        model.addAttribute("active", "clinic");
        return "clinic";
    }

    @PostMapping("/clinic/add")
    public String add(@RequestParam String customerName,
                      @RequestParam(required = false) String customerPhone,
                      @RequestParam(required = false) String customerAddress,
                      @RequestParam int serviceId,
                      @RequestParam BigDecimal price,
                      @RequestParam(required = false) String notes,
                      HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";

        notes = (notes == null || notes.isBlank()) ? null : notes.trim();
        customerName = customerName == null ? "" : customerName.trim();
        customerPhone = customerPhone == null || customerPhone.isBlank() ? null : customerPhone.trim();
        customerAddress = customerAddress == null || customerAddress.isBlank() ? null : customerAddress.trim();

        if (customerName.isEmpty() || customerName.length() > 100) {
            ra.addFlashAttribute("error", "Enter a customer name (up to 100 characters).");
        } else if (customerPhone != null && customerPhone.length() > 30 || customerAddress != null && customerAddress.length() > 255) {
            ra.addFlashAttribute("error", "Phone or address is too long.");
        } else if (price.signum() <= 0 || price.compareTo(MAX_PRICE) > 0) {
            ra.addFlashAttribute("error", "Enter a price above zero.");
        } else if (notes != null && notes.length() > 255) {
            ra.addFlashAttribute("error", "Notes can be at most 255 characters.");
        } else {
            try {
                clinicRepository.addJob(customerName, customerPhone, customerAddress, serviceId, user.getUserId(), price, notes);
                ra.addFlashAttribute("success", "Clinic job recorded as Pending.");
            } catch (DataIntegrityViolationException e) {
                ra.addFlashAttribute("error", "Choose a valid service.");
            }
        }
        return "redirect:/clinic";
    }

    @PostMapping("/clinic/{id}/done")
    public String done(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        if (session.getAttribute("user") == null) return "redirect:/login";

        if (clinicRepository.markDone(id) == 0) {
            ra.addFlashAttribute("error", "That job is already done or no longer exists.");
        } else {
            ra.addFlashAttribute("success", "Job #" + id + " marked as done.");
        }
        return "redirect:/clinic";
    }

    // Admin only
    @PostMapping("/clinic/{id}/delete")
    public String delete(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";
        if (!"Admin".equals(user.getRole())) return "redirect:/clinic";

        if (clinicRepository.deletePending(id) == 0) {
            ra.addFlashAttribute("error", "Only pending jobs can be deleted.");
        } else {
            ra.addFlashAttribute("success", "Pending job deleted.");
        }
        return "redirect:/clinic";
    }

    // Admin only
    @PostMapping("/clinic/services/add")
    public String addService(@RequestParam String name,
                             @RequestParam BigDecimal standardPrice,
                             HttpSession session, RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        if (user == null) return "redirect:/login";
        if (!"Admin".equals(user.getRole())) return "redirect:/clinic";

        name = name.trim();
        if (name.isEmpty() || name.length() > 100
                || standardPrice.signum() <= 0 || standardPrice.compareTo(MAX_PRICE) > 0) {
            ra.addFlashAttribute("error", "Enter a service name and a price above zero.");
        } else {
            clinicRepository.addService(name, standardPrice);
            ra.addFlashAttribute("success", "Service '" + name + "' was added.");
        }
        return "redirect:/clinic";
    }
}
