// Path: Appointement-system/src/main/java/com/clinic/appointment_system/controller/TransactionReportController.java
package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.service.TransactionReportService;
// Removed: jakarta.servlet.http.HttpServletRequest; // No longer needed here
import jakarta.validation.constraints.Email;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
// Removed: import org.springframework.ui.Model; // No longer needed for separate confirmation page

@Controller
@Validated
public class TransactionReportController {

    @Autowired
    private TransactionReportService transactionReportService;

    @GetMapping("/request-transaction-report")
    public String showTransactionReportForm() {
        return "request-transactions"; 
    }

    // Modified: This method now directly triggers the report sending
    @PostMapping("/send-transaction-report") // Changed endpoint name for clarity
    public String sendTransactionReportDirectly(
            @RequestParam @Email(message = "Please provide a valid email format.") String email,
            RedirectAttributes redirectAttributes) {

        try {
            boolean sent = transactionReportService.generateAndSendTransactionReport(email);

            if (sent) {
                redirectAttributes.addFlashAttribute("successMessage", "Your transaction report has been sent to " + email + ". Please check your inbox (and spam folder).");
            } else {
                // This could be due to patient not found or email sending failure
                redirectAttributes.addFlashAttribute("errorMessage", "Could not send the report. Please ensure the email is correct or try again later.");
            }
        } catch (Exception e) {
            System.err.println("Error sending transaction report directly for " + email + ": " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred. Please try again later.");
        }
        return "redirect:/request-transaction-report"; // Redirect back to the form page
    }

    // Removed: confirmAndSendTransactionReport method
    // Removed: @GetMapping("/confirm-transaction-report") mapping
}