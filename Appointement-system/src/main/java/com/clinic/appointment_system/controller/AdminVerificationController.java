package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.ui.Model;

import java.util.Optional;

@Controller
public class AdminVerificationController {

    @Autowired
    private UserService userService;

    @Autowired
    private AdminSignupController adminSignupController; // Inject AdminSignupController

    @GetMapping("/verify-admin")
    public String verifyAdminAccount(@RequestParam("token") String token,
                                     @RequestParam("email") String email,
                                     Model model) {
        // 1. Retrieve User from Temporary Storage
        User user = adminSignupController.unverifiedUsers.get(email);

        if (user != null && token.equals(user.getVerificationToken())) {
            // 2. Save User to Database
            user.setEnabled(true);
            user.setVerificationToken(null); // Clear the token
            userService.saveUser(user);

            // 3. Remove User from Temporary Storage
            adminSignupController.unverifiedUsers.remove(email);

            model.addAttribute("message", "Your admin account has been successfully verified. You can now log in.");
            return "verification-success"; // Create this template
        } else {
            model.addAttribute("error", "Invalid verification token or user not found.");
            return "verification-error"; // Create this template
        }
    }
}