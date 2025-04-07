package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.service.EmailService;
import com.clinic.appointment_system.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession; // Import HttpSession
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Controller
public class AdminSignupController {

    @Autowired
    private UserService userService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    // Temporary storage for unverified users (for demonstration)
    final Map<String, User> unverifiedUsers = new HashMap<>();

    @GetMapping("/admin-signup")
    public String showAdminSignupForm(Model model) {
        model.addAttribute("user", new User());
        System.out.println("Admin List: " + userService.findAllAdmins());
        return "admin-signup";
    }

    @PostMapping("/admin-signup")
    public String processAdminSignupForm(@Valid @ModelAttribute User user,
                                         BindingResult bindingResult,
                                         Model model,
                                         HttpServletRequest request) {
        if (bindingResult.hasErrors()) {
            return "admin-signup";
        }

        // Check if any admin users exist
        if (!userService.findAllAdmins().isEmpty()) {
            model.addAttribute("error", "Admin signup is disabled.");
            return "login"; // Or redirect to a "signup disabled" page
        }

        // 1. Generate Verification Token
        String verificationToken = UUID.randomUUID().toString();
        user.setVerificationToken(verificationToken);

        // 2. Encode Password
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // 3. Set Role and Enabled to false
        user.setRole("ADMIN");
        user.setEnabled(false);

        // 4. Store User in Temporary Storage (e.g., Map)
        unverifiedUsers.put(user.getEmail(), user);

        // 5. Send Verification Email
        String verificationUrl = getVerificationUrl(request, verificationToken, user.getEmail());
        String subject = "Verify your Admin Account";
        String text = "Please click the following link to verify your admin account: " + verificationUrl;
        emailService.sendEmail(user.getEmail(), subject, text);

        model.addAttribute("message", "Signup successful. Please check your email to verify your account.");
        return "signup-success"; // You'll need to create this template
    }

    private String getVerificationUrl(HttpServletRequest request, String token, String email) {
        String baseUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
        return baseUrl + "/verify-admin?token=" + token + "&email=" + email;
    }
}