package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/setup")
public class SetupController {

    @Autowired
    private AdminService adminService;

    /**
     * Check if setup is required (no admins exist)
     * If admins exist, redirect to login page
     */
    @GetMapping
    public String setupCheck(Model model) {
        // If admin already exists, redirect to login
        if (adminService.adminExists()) {
            return "redirect:/login";
        }
        
        // Otherwise show setup page
        model.addAttribute("user", new User());
        return "system-setup";
    }
    
    /**
     * Handle the creation of the first admin
     */
    @PostMapping("/create-admin")
    public String createFirstAdmin(@Valid @ModelAttribute User user, 
                                  BindingResult bindingResult,
                                  Model model) {
        // If admin already exists, redirect to login
        if (adminService.adminExists()) {
            model.addAttribute("error", "System is already set up");
            return "redirect:/login";
        }
        
        if (bindingResult.hasErrors()) {
            return "system-setup";
        }
        
        boolean success = adminService.createFirstAdmin(user, bindingResult);
        
        if (!success) {
            model.addAttribute("error", "Failed to create admin account");
            return "system-setup";
        }
        
        model.addAttribute("success", "System setup complete. You can now log in as an administrator.");
        return "setup-success";
    }
}