package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.service.VerificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class VerificationController {

    @Autowired
    private VerificationService verificationService;

    @GetMapping("/verify-doctor")
    public String verifyDoctor(@RequestParam("token") String token, 
                              @RequestParam("email") String email,
                              Model model) {
        boolean verified = verificationService.verifyDoctor(token, email);
        
        if (verified) {
            model.addAttribute("message", "Your doctor account has been verified. You can now log in.");
            return "verification-success";
        } else {
            model.addAttribute("message", "Doctor verification failed. The token may be invalid, expired, or the account is already active.");
            return "verification-failed"; // Consider a more generic failure page or pass specific error
        }
    }

    @GetMapping("/verify-staff") // New endpoint for staff
    public String verifyStaff(@RequestParam("token") String token,
                              @RequestParam("email") String email,
                              Model model) {
        boolean verified = verificationService.verifyStaff(token, email);
        if (verified) {
            model.addAttribute("message", "Your staff account has been verified. You can now log in.");
            return "verification-success";
        } else {
            model.addAttribute("message", "Staff verification failed. The token may be invalid, expired, or the account is already active.");
            return "verification-failed";
        }
    }
    
    @GetMapping("/verify-user")
    public String verifyUser(@RequestParam("token") String token, Model model) {
        // This might be for patient self-registration if you implement it
        // Ensure verifyUser in VerificationService uses a proper verification token lookup
        boolean verified = verificationService.verifyUser(token); 
        
        if (verified) {
            model.addAttribute("message", "Your account has been verified. You can now log in.");
            return "verification-success";
        } else {
            model.addAttribute("message", "Account verification failed. The token may be invalid or expired.");
            return "verification-failed";
        }
    }
}