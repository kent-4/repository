// File: Appointement-system/src/main/java/com/clinic/appointment_system/controller/StaffController.java
package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.dto.ServiceAppointmentDTO;
import com.clinic.appointment_system.dto.ServiceResultInputDTO;
import com.clinic.appointment_system.model.ServiceAppointment;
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
import java.util.Set;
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
    
    @GetMapping("/service-appointment/{id}/result")
    public String viewServiceAppointmentResultByStaff(@PathVariable Long id, Model model, Authentication authentication, RedirectAttributes redirectAttributes) {
        String staffEmail = authentication.getName();
        User currentStaffUser = userService.findByEmail(staffEmail)
                .orElseThrow(() -> new AccessDeniedException("Staff user not found."));

        if (!"STAFF".equals(currentStaffUser.getRole())) {
            throw new AccessDeniedException("User is not authorized staff.");
        }

        ServiceAppointment serviceAppointment = serviceAppointmentService.getServiceAppointmentById(id);
        if (serviceAppointment == null || serviceAppointment.getResult() == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Service Appointment (ID: " + id + ") or its Result not found.");
            return "redirect:/staff/dashboard";
        }

        // Authorization Check: Ensure the staff member is either assigned or qualified for the service.
        boolean isAssigned = serviceAppointment.getAssignedStaff() != null && serviceAppointment.getAssignedStaff().getId().equals(currentStaffUser.getId());
        boolean isQualified = false;
        if (!isAssigned) {
            Staff staffProfile = staffRepository.findByUserAccountId(currentStaffUser.getId())
                .orElseThrow(() -> new AccessDeniedException("Staff profile not found for user."));
            
            Set<Long> qualifiedServiceIds = staffProfile.getQualifiedServices().stream()
                                            .map(com.clinic.appointment_system.model.Service::getId)
                                            .collect(Collectors.toSet());
            
            if (serviceAppointment.getServices() != null) { // Check if services list is not null
                isQualified = serviceAppointment.getServices().stream()
                                .anyMatch(serviceInAppointment -> qualifiedServiceIds.contains(serviceInAppointment.getId()));
            }
        }

        if (!isAssigned && !isQualified) {
             redirectAttributes.addFlashAttribute("errorMessage", "You are not authorized to view the results for Service Appointment ID: " + id + ".");
            return "redirect:/staff/dashboard";
        }

        model.addAttribute("serviceAppointment", serviceAppointment);
        model.addAttribute("clinicName", "Our Clinic"); // Make dynamic if needed via application.properties or DB
        model.addAttribute("clinicAddress", "123 Health St, Wellness City, Metro Manila"); // Example
        model.addAttribute("clinicContact", "(02) 8888-7777"); // Example
        
        // For "Reviewed By (Doctor)" field in the report:
        // If the report should show who entered it when staff views it, or if it's always a doctor's review slot
        User enteredBy = serviceAppointment.getResult().getEnteredByStaff();
        if (enteredBy != null && "STAFF".equals(enteredBy.getRole()) && enteredBy.getId().equals(currentStaffUser.getId())) {       
             model.addAttribute("reviewingDoctorName", "N/A"); // Or logic to find an actual reviewing doctor if applicable
        }
        return "view-service-result"; // Reuses the existing template
    }
    
    
}