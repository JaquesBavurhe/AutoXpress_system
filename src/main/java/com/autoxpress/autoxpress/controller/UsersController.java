package com.autoxpress.autoxpress.controller;

import com.autoxpress.autoxpress.model.User;
import com.autoxpress.autoxpress.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UsersController {

    @Autowired
    private UserRepository userRepository;

    // Returns the logged-in user only if they are an Admin, otherwise null
    private User currentAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return (user != null && "Admin".equals(user.getRole())) ? user : null;
    }

    @GetMapping("/users")
    public String list(HttpSession session, Model model) {
        User admin = currentAdmin(session);
        if (admin == null) return "redirect:/dashboard";

        model.addAttribute("user", admin);
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("active", "users");
        return "users";
    }

    @PostMapping("/users/add")
    public String add(@RequestParam String username,
                      @RequestParam String fullName,
                      @RequestParam String password,
                      @RequestParam String role,
                      HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        username = username.trim();
        fullName = fullName.trim();
        boolean validRole = role.equals("Admin") || role.equals("Attendant");

        if (username.isEmpty() || fullName.isEmpty() || password.length() < 6 || !validRole) {
            ra.addFlashAttribute("error", "Fill in every field. The password needs at least 6 characters.");
            return "redirect:/users";
        }

        try {
            userRepository.createUser(username, password, fullName, role);
            ra.addFlashAttribute("success", "User '" + username + "' was created.");
        } catch (DuplicateKeyException e) {
            ra.addFlashAttribute("error", "The username '" + username + "' is already taken.");
        }
        return "redirect:/users";
    }

    @PostMapping("/users/{id}/reset-password")
    public String resetPassword(@PathVariable int id,
                                @RequestParam String newPassword,
                                HttpSession session, RedirectAttributes ra) {
        if (currentAdmin(session) == null) return "redirect:/dashboard";

        if (newPassword.length() < 6) {
            ra.addFlashAttribute("error", "The new password needs at least 6 characters.");
        } else {
            userRepository.resetPassword(id, newPassword);
            ra.addFlashAttribute("success", "Password updated.");
        }
        return "redirect:/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggle(@PathVariable int id, @RequestParam boolean activate,
                         HttpSession session, RedirectAttributes ra) {
        User admin = currentAdmin(session);
        if (admin == null) return "redirect:/dashboard";

        if (id == admin.getUserId()) {
            ra.addFlashAttribute("error", "You cannot deactivate your own account.");
        } else {
            userRepository.setActive(id, activate);
            ra.addFlashAttribute("success", activate ? "User activated." : "User deactivated.");
        }
        return "redirect:/users";
    }
}