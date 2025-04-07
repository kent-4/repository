package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
public class ResetPasswordController {

    @Autowired
    private UserService userService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam("token") String token, Model model) {
        Optional<User> userOptional = userService.findByResetToken(token);
        if (userOptional.isPresent()) {
            model.addAttribute("token", token);
            return "reset-password"; // Create this Thymeleaf template
        } else {
            model.addAttribute("error", "Invalid or expired reset token.");
            return "login"; // Or another appropriate page
        }
    }

    @PostMapping("/reset-password")
    public String resetPassword(@RequestParam("token") String token,
                                @RequestParam("password") String password,
                                @RequestParam("confirmPassword") String confirmPassword,
                                Model model) {
        Optional<User> userOptional = userService.findByResetToken(token);
        if (!userOptional.isPresent()) {
            model.addAttribute("error", "Invalid or expired reset token.");
            return "login";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Passwords do not match.");
            model.addAttribute("token", token);
            return "reset-password";
        }

        // Password complexity check (example)
        if (password.length() < 8) {
            model.addAttribute("error", "Password must be at least 8 characters long.");
            model.addAttribute("token", token);
            return "reset-password";
        }

        User user = userOptional.get();
        String encodedPassword = passwordEncoder.encode(password);
        user.setPassword(encodedPassword);
        user.setResetToken(null); // Clear the reset token
        userService.saveUser(user);

        model.addAttribute("success", "Password reset successfully.");
        return "login"; // Or a "success" page
    }
}