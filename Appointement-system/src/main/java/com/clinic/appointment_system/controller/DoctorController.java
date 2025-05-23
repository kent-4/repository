// Path: Appointement-system/src/main/java/com/clinic/appointment_system/controller/DoctorController.java
package com.clinic.appointment_system.controller;

import java.time.DayOfWeek; // New import
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime; // New import
import java.time.format.DateTimeParseException; // New import
import java.util.ArrayList;
import java.util.Comparator; // New import
import java.util.List;
import java.util.Map; // New import
import java.util.Optional;
import java.util.stream.Collectors; // New import
import java.util.EnumSet; // New import


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils; // Import StringUtils
import org.springframework.validation.BindingResult; // New import
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes; // New import

import com.clinic.appointment_system.dto.CombinedPatientHistoryDTO;
import com.clinic.appointment_system.dto.PatientAppointmentHistoryDTO;
import com.clinic.appointment_system.dto.ServiceAppointmentHistoryDTO;
import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorAvailability;
import com.clinic.appointment_system.model.DoctorScheduleRule; // New import
import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.repository.DoctorAvailabilityRepository;
import com.clinic.appointment_system.service.AppointmentService;
import com.clinic.appointment_system.service.DoctorService;
import com.clinic.appointment_system.service.PatientService;
import com.clinic.appointment_system.service.ServiceAppointmentService;
import com.clinic.appointment_system.service.ServiceService;

import jakarta.transaction.Transactional;


@Controller
@RequestMapping("/doctor")
public class DoctorController {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private DoctorService doctorService;
    
    @Autowired
    private PatientService patientService;
    
    @Autowired
    private DoctorAvailabilityRepository availabilityRepository;
    
    @Autowired
    private ServiceAppointmentService serviceAppointmentService;
    
    @Autowired
    private ServiceService serviceService;
    
    

    // Dashboard method remains the same
    @GetMapping("/dashboard")
    public String doctorDashboard(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String period,
            @RequestParam(required = false, defaultValue = "newest") String sort,
            @RequestParam(required = false) String search,
            Model model,
            Authentication authentication) {

        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);
        if (doctor == null) {
            return "redirect:/login?error=Doctor profile not found";
        }

        List<Appointment> appointments = doctorService.getDoctorAppointments(
                doctor.getDoctorId(), status, period, sort, search);

        model.addAttribute("appointments", appointments);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPeriod", period);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("searchTerm", search);
        model.addAttribute("doctorName", doctor.getFirstName() + " " + doctor.getLastName());

        // Add all services to the model for the findings modal
        List<Service> allClinicServices = serviceService.getAllServices();
        model.addAttribute("allClinicServices", allClinicServices);

        return "doctor-dashboard";
    }
    
    
    
    
    @PostMapping("/appointments/{appointmentId}/findings")
    public String saveAppointmentFindings(@PathVariable Long appointmentId,
                                          @RequestParam("findings") String findings,
                                          @RequestParam(name = "recommendedServiceIds", required = false) List<Long> recommendedServiceIds, // Changed
                                          @RequestParam(name = "doctorReferralNotes", required = false) String doctorReferralNotes,     // New
                                          @RequestParam(name = "alertStaffForBooking", required = false, defaultValue = "false") boolean alertStaffForBooking,
                                          Authentication authentication,
                                          RedirectAttributes redirectAttributes) {
        try {
            String email = authentication.getName();
            Doctor currentDoctor = doctorService.findDoctorByEmail(email);
            if (currentDoctor == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Unable to identify logged-in doctor.");
                return "redirect:/doctor/dashboard";
            }

            appointmentService.saveDoctorFindingsAndReferral(appointmentId, findings, recommendedServiceIds, doctorReferralNotes, alertStaffForBooking, currentDoctor); // Pass new params

            if (alertStaffForBooking && recommendedServiceIds != null && !recommendedServiceIds.isEmpty()) {
                redirectAttributes.addFlashAttribute("successMessage", "Findings saved and referral (with specific services) sent to staff for appointment ID " + appointmentId + ".");
            } else {
                redirectAttributes.addFlashAttribute("successMessage", "Findings saved successfully for appointment ID " + appointmentId + ".");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error saving findings: " + e.getMessage());
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Authorization error: " + e.getMessage());
        } 
        catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred while saving findings: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace(); 
        }
        return "redirect:/doctor/dashboard";
    }

    
    @PostMapping("/appointments/{id}/no-show")
    public String markAppointmentNoShow(@PathVariable("id") Long appointmentId, RedirectAttributes redirectAttributes) {
         try {
            appointmentService.markAppointmentNoShow(appointmentId);
             redirectAttributes.addFlashAttribute("successMessage", "Appointment marked as No Show successfully.");
        } catch (IllegalArgumentException | IllegalStateException e) { // Catch specific exceptions
             redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
             redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred while marking the appointment as No Show.");
             // Log e
        }
        return "redirect:/doctor/dashboard"; // Redirect back to doctor dashboard
    }

    // Refactored Availability/Schedule Management View
    @GetMapping("/availability")
    public String doctorAvailability(Model model, Authentication authentication) {
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);
        if (doctor == null) {
             return "redirect:/login?error=Doctor profile not found";
        }

        // Fetch recurring schedule rules, sorted by day of week
        List<DoctorScheduleRule> scheduleRules = doctorService.getDoctorScheduleRules(doctor.getDoctorId());
        scheduleRules.sort(Comparator.comparing(DoctorScheduleRule::getDayOfWeek));

         // Create a map for easy access in Thymeleaf
        Map<DayOfWeek, DoctorScheduleRule> scheduleMap = scheduleRules.stream()
            .collect(Collectors.toMap(DoctorScheduleRule::getDayOfWeek, rule -> rule));


        // Fetch specific off days
        List<DoctorAvailability> offDays = doctorService.getDoctorOffDays(doctor.getDoctorId());
         // Sort off days by date
        offDays.sort(Comparator.comparing(DoctorAvailability::getStartTimestamp));


        model.addAttribute("doctorName", doctor.getFirstName() + " " + doctor.getLastName());
        model.addAttribute("scheduleRules", scheduleRules); // Pass the list
        model.addAttribute("scheduleMap", scheduleMap); // Pass the map
        model.addAttribute("allDaysOfWeek", EnumSet.allOf(DayOfWeek.class)); // Pass all days for the form
        model.addAttribute("offDays", offDays); // Pass existing off-days

        // Prepare a new rule object for the "add" form if needed, or handle edits differently
         model.addAttribute("newScheduleRule", new DoctorScheduleRule());
         model.addAttribute("newOffDay", new DoctorAvailability()); // For the off-day form

        return "doctor-availability"; // Point to the updated template
    }

    // --- REMOVED Ad-hoc Availability POST ---
    // @PostMapping("/availability")
    // public String saveAvailability(@ModelAttribute DoctorAvailability availability, Authentication authentication) { ... }
    // --- END REMOVED ---

    // --- FIXED: Endpoint to Save/Update MULTIPLE Recurring Schedule Rules ---
    @PostMapping("/schedule/rules/save") // Changed path to reflect batch operation
    @Transactional // Wrap the entire operation in a transaction
    public String saveOrUpdateScheduleRules(
        @RequestParam("dayOfWeek") List<DayOfWeek> daysOfWeek, // Expect a list of days
        @RequestParam("startTime") List<String> startTimes,   // Expect a list of start times
        @RequestParam("endTime") List<String> endTimes,     // Expect a list of end times
        Authentication authentication,
        RedirectAttributes redirectAttributes) {

        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);
        if (doctor == null) {
             redirectAttributes.addFlashAttribute("errorMessage", "Doctor profile not found.");
            return "redirect:/doctor/availability";
        }

        if (daysOfWeek.size() != startTimes.size() || daysOfWeek.size() != endTimes.size()) {
             redirectAttributes.addFlashAttribute("errorMessage", "Input data mismatch. Please check your submission.");
             return "redirect:/doctor/availability";
        }

        boolean allSuccess = true;
        StringBuilder errorMessages = new StringBuilder();
        StringBuilder successMessages = new StringBuilder();

        for (int i = 0; i < daysOfWeek.size(); i++) {
            DayOfWeek dayOfWeek = daysOfWeek.get(i);
            String startTimeStr = startTimes.get(i);
            String endTimeStr = endTimes.get(i);

            try {
                // Check if both times are blank (user wants to remove schedule for this day)
                 if (!StringUtils.hasText(startTimeStr) && !StringUtils.hasText(endTimeStr)) {
                    // Attempt to delete existing rule if times are blank
                    Optional<DoctorScheduleRule> existingRuleOpt = doctorService.getDoctorScheduleRuleByDay(doctor.getDoctorId(), dayOfWeek);
                    if (existingRuleOpt.isPresent()) {
                         doctorService.deleteScheduleRuleByDay(doctor.getDoctorId(), dayOfWeek);
                        successMessages.append("Schedule for ").append(dayOfWeek).append(" removed. ");
                    }
                    continue; // Move to the next day
                 }

                 // Check if only one time is blank (invalid input)
                 if (!StringUtils.hasText(startTimeStr) || !StringUtils.hasText(endTimeStr)) {
                    errorMessages.append("Both start and end times are required for ").append(dayOfWeek)
                                 .append(", or leave both blank to remove the schedule. ");
                    allSuccess = false;
                    continue; // Move to the next day but mark as failure
                 }


                // If times are provided, parse and validate
                LocalTime startTime = LocalTime.parse(startTimeStr);
                LocalTime endTime = LocalTime.parse(endTimeStr);

                if (startTime.isAfter(endTime) || startTime.equals(endTime)) {
                    errorMessages.append("End time must be after start time for ").append(dayOfWeek).append(". ");
                    allSuccess = false;
                    continue; // Move to the next day but mark as failure
                }

                // Check if a rule already exists for this day
                Optional<DoctorScheduleRule> existingRuleOpt = doctorService.getDoctorScheduleRuleByDay(doctor.getDoctorId(), dayOfWeek);

                DoctorScheduleRule ruleToSave;
                if (existingRuleOpt.isPresent()) {
                    // Update existing rule
                    ruleToSave = existingRuleOpt.get();
                    ruleToSave.setStartTime(startTime);
                    ruleToSave.setEndTime(endTime);
                     successMessages.append("Schedule for ").append(dayOfWeek).append(" updated. ");
                } else {
                    // Create new rule
                    ruleToSave = new DoctorScheduleRule(doctor, dayOfWeek, startTime, endTime);
                    successMessages.append("Schedule for ").append(dayOfWeek).append(" added. ");
                }

                doctorService.saveScheduleRule(ruleToSave);

            } catch (DateTimeParseException e) {
                 errorMessages.append("Invalid time format provided for ").append(dayOfWeek).append(". ");
                 allSuccess = false;
            } catch (Exception e) {
                errorMessages.append("Error saving schedule for ").append(dayOfWeek).append(": ").append(e.getMessage()).append(". ");
                 allSuccess = false;
            }
        }


        if (allSuccess) {
             redirectAttributes.addFlashAttribute("successMessage", "Weekly schedule updated successfully. " + successMessages.toString().trim());
        } else {
            // Add accumulated success messages even if there were errors for other days
            if (successMessages.length() > 0) {
                 redirectAttributes.addFlashAttribute("successMessage", successMessages.toString().trim());
            }
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update full schedule. Errors: " + errorMessages.toString().trim());
        }


        return "redirect:/doctor/availability";
    }


    // --- REMOVED single schedule/rule/delete POST (handled within batch save) ---
    // @PostMapping("/schedule/rule/delete")
    // public String deleteScheduleRule(...) { ... }
    // --- END REMOVED ---


    // --- Endpoint to Set Specific Off Day (Remains largely the same) ---
    @PostMapping("/offday/add")
    public String addDoctorOffDay(@RequestParam("offDayDate") String offDayDateStr, Authentication authentication, RedirectAttributes redirectAttributes) {
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);
        if (doctor == null) {
             redirectAttributes.addFlashAttribute("errorMessage", "Doctor profile not found.");
             return "redirect:/doctor/availability";
        }

        try {
            LocalDate offDayDate = LocalDate.parse(offDayDateStr);
             // Check if date is in the past
             if (offDayDate.isBefore(LocalDate.now())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Cannot set off days in the past.");
                return "redirect:/doctor/availability";
            }
            doctorService.saveDoctorOffDay(doctor.getDoctorId(), offDayDate.atStartOfDay()); // Pass LocalDateTime
            redirectAttributes.addFlashAttribute("successMessage", "Off day for " + offDayDateStr + " added successfully.");
        } catch (DateTimeParseException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid date format for off day.");
        } catch (Exception e) {
             // Catch potential duplicate off-day message or other errors from service
            redirectAttributes.addFlashAttribute("errorMessage", "Error adding off day: " + e.getMessage());
        }

        return "redirect:/doctor/availability";
    }

     // --- Endpoint to Remove Specific Off Day (Remains the same) ---
    @PostMapping("/offday/delete")
    public String deleteDoctorOffDay(@RequestParam("availabilityId") Long availabilityId, Authentication authentication, RedirectAttributes redirectAttributes) {
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);
        if (doctor == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Doctor profile not found.");
            return "redirect:/doctor/availability";
        }

        // Verify the availability record belongs to the logged-in doctor and is an off-day
        DoctorAvailability offDay = availabilityRepository.findById(availabilityId).orElse(null);
        if (offDay == null || !offDay.getDoctor().getDoctorId().equals(doctor.getDoctorId()) || !offDay.isOffDay()) {
             redirectAttributes.addFlashAttribute("errorMessage", "Invalid off-day record specified or not found.");
            return "redirect:/doctor/availability";
        }

         try {
            availabilityRepository.deleteById(availabilityId);
             redirectAttributes.addFlashAttribute("successMessage", "Off day removed successfully.");
        } catch (Exception e) {
             redirectAttributes.addFlashAttribute("errorMessage", "Error removing off day: " + e.getMessage());
        }

        return "redirect:/doctor/availability";
    }

    // Appointment confirmation/completion methods remain the same
    @PostMapping("/appointments/{id}/confirm")
    public String confirmAppointment(@PathVariable("id") Long appointmentId, RedirectAttributes redirectAttributes) {
        try {
            appointmentService.confirmAppointment(appointmentId);
             redirectAttributes.addFlashAttribute("successMessage", "Appointment confirmed successfully.");
        } catch (IllegalArgumentException e) {
             redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
             redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred while confirming the appointment.");
        }
        return "redirect:/doctor/dashboard";
    }

    @PostMapping("/appointments/{id}/done")
    public String markAppointmentDone(@PathVariable("id") Long appointmentId, RedirectAttributes redirectAttributes) {
         try {
            appointmentService.markAppointmentDone(appointmentId);
             redirectAttributes.addFlashAttribute("successMessage", "Appointment marked as done successfully.");
        } catch (IllegalArgumentException e) {
             redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
             redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred while completing the appointment.");
        }
        return "redirect:/doctor/dashboard";
    }

    /**
     * AJAX endpoint to fetch a specific patient's combined appointment history.
     */
    @GetMapping("/api/patient/{patientId}/history")
    @ResponseBody
    public ResponseEntity<?> getCombinedPatientHistoryApi(@PathVariable Long patientId, Authentication authentication) {
        String email = authentication.getName();
        Doctor currentDoctor = doctorService.findDoctorByEmail(email);
        if (currentDoctor == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Doctor not authenticated.");
        }

        // Fetch Consultation Appointments
        List<Appointment> consultationAppointments = appointmentService.getAppointmentsForPatient(patientId);
        List<PatientAppointmentHistoryDTO> consultationDTOs = new ArrayList<>();
        if (consultationAppointments != null) {
            consultationDTOs = consultationAppointments.stream()
                .map(PatientAppointmentHistoryDTO::new)
                .collect(Collectors.toList());
        }

        // Fetch Service Appointments
        // Assuming you have a method in ServiceAppointmentService like getServiceAppointmentsForPatient(patientId)
        // If not, you'll need to add it or fetch via repository here.
        // For this example, let's add it to ServiceAppointmentService.
        List<ServiceAppointment> serviceAppointments = serviceAppointmentService.getServiceAppointmentsForPatient(patientId); // You'll need to create this method
        List<ServiceAppointmentHistoryDTO> serviceDTOs = new ArrayList<>();
        if (serviceAppointments != null) {
            serviceDTOs = serviceAppointments.stream()
                .map(ServiceAppointmentHistoryDTO::new)
                .collect(Collectors.toList());
        }
        
        CombinedPatientHistoryDTO combinedHistory = new CombinedPatientHistoryDTO(consultationDTOs, serviceDTOs);
        return ResponseEntity.ok(combinedHistory);
    }

    /**
     * Displays the printable result page for a specific service appointment.
     */
    @GetMapping("/service-appointment/{id}/result")
    public String viewServiceAppointmentResult(@PathVariable Long id, Model model, Authentication authentication) {
        String doctorEmail = authentication.getName();
        Doctor currentDoctor = doctorService.findDoctorByEmail(doctorEmail);
        if (currentDoctor == null) {
            throw new AccessDeniedException("Only authenticated doctors can view results.");
        }

        ServiceAppointment serviceAppointment = serviceAppointmentService.getServiceAppointmentById(id); // Ensure this fetches the full SA with its Result and Parameters
        if (serviceAppointment == null || serviceAppointment.getResult() == null) { // Check if result exists
            // You might want to redirect or show a "results not ready" page
            // For now, throwing 404 if either is missing for simplicity, or if result must exist
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service Appointment or its Result not found");
        }

        model.addAttribute("serviceAppointment", serviceAppointment);
        model.addAttribute("clinicName", "Our Clinic"); // Make dynamic if needed
        model.addAttribute("clinicAddress", "123 Health St, Wellness City, Metro Manila");
        model.addAttribute("clinicContact", "(02) 8888-7777");
        model.addAttribute("reviewingDoctorName", currentDoctor.getFirstName() + " " + currentDoctor.getLastName());

        return "view-service-result"; // Name of your new Thymeleaf template
    }
    
}