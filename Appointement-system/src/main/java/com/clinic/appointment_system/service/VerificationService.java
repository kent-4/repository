package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Service
public class VerificationService {

    @Autowired
    private UserService userService;
    
    @Autowired
    private AdminService adminService;

    /**
     * Verifies a doctor account using the provided token and email
     * 
     * @param token The verification token
     * @param email The doctor's email
     * @return boolean indicating if verification was successful
     */
    public boolean verifyDoctor(String token, String email) {
        // Get the unverified users from AdminService
        Map<String, User> unverifiedUsers = adminService.getUnverifiedUsers();
        
        // Check if email exists in unverified users
        if (!unverifiedUsers.containsKey(email)) {
            return false;
        }
        
        // Get the user and check token
        User user = unverifiedUsers.get(email);
        if (!user.getVerificationToken().equals(token)) {
            return false;
        }
        
        // Enable user and save
        user.setEnabled(true);
        user.setVerificationToken(null); // Clear the token
        userService.saveUser(user);
        
        // Remove from unverified users
        unverifiedUsers.remove(email);
        
        return true;
    }
    
    /**
     * Verifies a user account using the provided token
     * 
     * @param token The verification token
     * @return boolean indicating if verification was successful
     */
    public boolean verifyUser(String token) {
        Optional<User> userOpt = userService.findByResetToken(token);
        
        if (userOpt.isEmpty()) {
            return false;
        }
        
        User user = userOpt.get();
        user.setEnabled(true);
        user.setVerificationToken(null); // Clear the token
        userService.saveUser(user);
        
        return true;
    }
}