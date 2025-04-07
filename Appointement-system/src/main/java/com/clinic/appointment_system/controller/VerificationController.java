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
            model.addAttribute("message", "Verification failed. The token may be invalid or expired.");
            return "verification-failed";
        }
    }
    
    @GetMapping("/verify-user")
    public String verifyUser(@RequestParam("token") String token, Model model) {
        boolean verified = verificationService.verifyUser(token);
        
        if (verified) {
            model.addAttribute("message", "Your account has been verified. You can now log in.");
            return "verification-success";
        } else {
            model.addAttribute("message", "Verification failed. The token may be invalid or expired.");
            return "verification-failed";
        }
    }
}