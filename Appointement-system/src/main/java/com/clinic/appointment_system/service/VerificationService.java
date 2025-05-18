// Appointement-system/src/main/java/com/clinic/appointment_system/service/VerificationService.java
package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class VerificationService {

    @Autowired
    private UserService userService;

    @Transactional
    public boolean verifyDoctor(String token, String email) {
        Optional<User> userOpt = userService.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            // Ensure it's a DOCTOR, token matches, and not already enabled
            if ("DOCTOR".equals(user.getRole()) && token.equals(user.getVerificationToken()) && !user.isEnabled()) {
                user.setEnabled(true);
                user.setVerificationToken(null); // Clear token after use
                userService.saveUser(user);
                return true;
            }
        }
        return false;
    }

    @Transactional
    public boolean verifyStaff(String token, String email) {
        Optional<User> userOpt = userService.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            // Ensure it's a STAFF, token matches, and not already enabled
            if ("STAFF".equals(user.getRole()) && token.equals(user.getVerificationToken()) && !user.isEnabled()) {
                user.setEnabled(true);
                user.setVerificationToken(null); // Clear token after use
                userService.saveUser(user);
                return true;
            }
        }
        return false;
    }
    
    @Transactional
    public boolean verifyAdmin(String token, String email) { // Added for completeness if AdminSignupController uses a similar flow
        Optional<User> userOpt = userService.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if ("ADMIN".equals(user.getRole()) && token.equals(user.getVerificationToken()) && !user.isEnabled()) {
                user.setEnabled(true);
                user.setVerificationToken(null);
                userService.saveUser(user);
                return true;
            }
        }
        return false;
    }


    // This method seems to be for a different purpose (e.g. password reset token)
    // Or if it is for generic user verification, it should use 'verificationToken'
    @Transactional
    public boolean verifyUser(String token) {
        // If this is truly for general user verification (not specific role)
        // You might need a findByVerificationToken in UserRepository/UserService
        // Optional<User> userOpt = userService.findByVerificationToken(token); 
        
        // Current implementation uses findByResetToken, which is likely for password resets
        Optional<User> userOpt = userService.findByResetToken(token); 
        
        if (userOpt.isEmpty()) {
            return false;
        }
        
        User user = userOpt.get();
        if (user.isEnabled()) return true; // Already verified or enabled

        user.setEnabled(true);
        // Decide if verificationToken or resetToken should be cleared based on the intent
        if (token.equals(user.getVerificationToken())) {
            user.setVerificationToken(null); 
        }
        // If it was a reset token, it should be cleared upon successful password reset, not here.
        
        userService.saveUser(user);
        return true;
    }
}