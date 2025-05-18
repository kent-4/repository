// File: Appointement-system/src/main/java/com/clinic/appointment_system/controller/StaffController.java
package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.dto.ServiceAppointmentDTO;
import com.clinic.appointment_system.dto.ServiceResultInputDTO;
import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.StaffRepository;
import com.clinic.appointment_system.service.ServiceAppointmentService;
import com.clinic.appointment_system.service.UserService;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable; // Added
import org.springframework.web.bind.annotation.PostMapping; // Added
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam; // Added
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/staff")
public class StaffController {

    @Autowired
    private UserService userService;

    @Autowired
    private StaffRepository staffRepository;

    @Autowired
    private ServiceAppointmentService serviceAppointmentService;

    @GetMapping("/dashboard")
    public String staffDashboard(Model model, Authentication authentication, RedirectAttributes redirectAttributes) {
        String email = authentication.getName();
        User currentUser = userService.findByEmail(email)
            .orElseThrow(() -> new IllegalStateException("Authenticated user not found."));

        if (!"STAFF".equals(currentUser.getRole())) {
            return "redirect:/login?error=unauthorized";
        }

        staffRepository.findByUserAccountId(currentUser.getId())
            .orElseThrow(() -> {
                redirectAttributes.addFlashAttribute("errorMessage", "Staff profile not found for your user account.");
                return new IllegalStateException("Staff profile not found for user: " + email);
            });

        model.addAttribute("staffName", currentUser.getFirstName() + " " + currentUser.getLastName());
        
        List<ServiceAppointmentDTO> myCompletedOrAssignedAppointments = serviceAppointmentService.getServiceAppointmentsForStaff(currentUser.getId());
        model.addAttribute("myServiceAppointments", myCompletedOrAssignedAppointments);
        
        List<ServiceAppointmentDTO> actionableAppointments = serviceAppointmentService.getActionableServiceAppointmentsForStaff(currentUser);
        model.addAttribute("actionableServiceAppointments", actionableAppointments);
        
        model.addAttribute("welcomeMessage", "Manage service appointments and input results.");
        if (!model.containsAttribute("resultInput")) { // Check if not already added by flash attributes
            model.addAttribute("resultInput", new ServiceResultInputDTO());
        }
        return "staff-dashboard";
    }

    
    
 // Using @ModelAttribute for easier binding from standard HTML forms
    // If you use JavaScript to submit JSON, then use @RequestBody
    @PostMapping("/service-appointments/{appointmentId}/complete")
    public String completeServiceAndSubmitResults(
            @PathVariable Long appointmentId,
            @Valid @ModelAttribute("resultInput") ServiceResultInputDTO resultInput, // Bind form data to DTO
            BindingResult bindingResult,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String staffEmail = authentication.getName();
        User completingStaff = userService.findByEmail(staffEmail)
                                   .orElseThrow(() -> new IllegalStateException("Authenticated staff user not found."));

        // For displaying specific error messages related to parameters if needed
        // This requires more advanced error handling in Thymeleaf or via flash attributes.
        if (bindingResult.hasErrors()) {
            String errors = bindingResult.getFieldErrors().stream()
                                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                                .collect(Collectors.joining("<br/>"));
            redirectAttributes.addFlashAttribute("detailedResultError_" + appointmentId, "Validation errors: <br/>" + errors);
            // To re-open the modal with errors is complex with redirects.
            // An AJAX solution would be better for inline modal error display.
            // For now, we'll show a general error and a hint to reopen.
            redirectAttributes.addFlashAttribute("errorMessage", "Validation failed for Appointment ID " + appointmentId + ". Please correct the input. Details: " + errors);
            redirectAttributes.addFlashAttribute("openModalForAppointmentId", appointmentId); // JS can use this
            return "redirect:/staff/dashboard";
        }

        try {
            serviceAppointmentService.saveDetailedServiceResult(appointmentId, completingStaff, resultInput);
            redirectAttributes.addFlashAttribute("successMessage", "Service Appointment ID " + appointmentId + " results saved and marked as complete.");
        } catch (AccessDeniedException ade) {
            redirectAttributes.addFlashAttribute("errorMessage", "Authorization Failed: " + ade.getMessage());
        } catch (EntityNotFoundException enfe) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + enfe.getMessage());
        } catch (IllegalStateException ise) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid Action: " + ise.getMessage());
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred: " + e.getMessage());
            System.err.println("Error completing service appointment results by staff: " + e.getMessage());
            e.printStackTrace();
        }
        return "redirect:/staff/dashboard";
    }
    
    
}