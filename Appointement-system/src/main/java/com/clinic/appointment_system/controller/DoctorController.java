// Path: Appointement-system/src/main/java/com/clinic/appointment_system/controller/DoctorController.java
package com.clinic.appointment_system.controller;

import java.io.IOException;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import com.clinic.appointment_system.model.Referral;
import com.clinic.appointment_system.model.ReferralType;
import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.DoctorAvailabilityRepository;
import com.clinic.appointment_system.service.AppointmentService;
import com.clinic.appointment_system.service.DoctorService;
import com.clinic.appointment_system.service.EmailService;
import com.clinic.appointment_system.service.PatientService;
import com.clinic.appointment_system.service.PdfGenerationService;
import com.clinic.appointment_system.service.ServiceAppointmentService;
import com.clinic.appointment_system.service.ServiceService;
import com.clinic.appointment_system.service.UserService;
import com.lowagie.text.DocumentException;
import com.clinic.appointment_system.service.ReferralService;

import jakarta.persistence.EntityNotFoundException;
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
    
    @Autowired
    private ReferralService referralService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private PdfGenerationService pdfGenerationService;
    
    @Autowired
    private UserService userService;
    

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
        Doctor currentDoctor = doctorService.findDoctorByEmail(email);
        if (currentDoctor == null) {
            return "redirect:/login?error=Doctor profile not found";
        }

        List<Appointment> appointments = doctorService.getDoctorAppointments(
                currentDoctor.getDoctorId(), status, period, sort, search);

        model.addAttribute("appointments", appointments);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPeriod", period);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("searchTerm", search);
        model.addAttribute("doctorName", currentDoctor.getFirstName() + " " + currentDoctor.getLastName());
        model.addAttribute("currentDoctorId", currentDoctor.getDoctorId()); // Add current doctor's ID for convenience

        // Fetch all services for the findings modal (already present)
        List<Service> allClinicServices = serviceService.getAllServices();
        model.addAttribute("allClinicServices", allClinicServices);

        // New: Fetch all doctors and filter out the current one for the "Refer to Internal Doctor" dropdown
        List<Doctor> allDoctorsInClinic = doctorService.getAllDoctors();
        List<Doctor> otherDoctorsInClinic = allDoctorsInClinic.stream()
                .filter(doc -> !doc.getDoctorId().equals(currentDoctor.getDoctorId()))
                .collect(Collectors.toList());
        model.addAttribute("otherDoctorsInClinic", otherDoctorsInClinic);
        
        // Fetch existing referrals for each appointment to display letter actions
        // This could be done here or fetched via AJAX when modal opens. For simplicity now, let's assume
        // if an appointment has an external referral, the template can conditionally show buttons.
        // We might need a more direct way to know if an Appointment.id has an associated EXTERNAL Referral.
        // For now, the referral creation is the focus for the modal.

        return "doctor-dashboard";
    }
    
    @GetMapping("/referral/{referralId}/letter/download")
    public ResponseEntity<byte[]> downloadReferralLetter(@PathVariable Long referralId, Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new AccessDeniedException("User not found."));
            Doctor currentDoctor = doctorService.findDoctorByEmail(currentUser.getEmail());
            if (currentDoctor == null) {
                throw new AccessDeniedException("Doctor profile not found for current user.");
            }

            Referral referral = referralService.getReferralById(referralId);
            if (referral == null) {
                // Consider redirecting with error if used from a full page refresh context
                // For direct API call, returning 404 or error response is better.
                // This is a GET so it's likely a direct link or button.
                throw new EntityNotFoundException("Referral not found with ID: " + referralId);
            }

            // Authorization: Ensure the current doctor is the one who made the referral
            if (!referral.getReferringDoctor().getDoctorId().equals(currentDoctor.getDoctorId())) {
                throw new AccessDeniedException("You are not authorized to download this referral letter.");
            }

            if (referral.getReferralType() != ReferralType.EXTERNAL) {
                 throw new IllegalArgumentException("Referral letters can only be generated for EXTERNAL referrals.");
            }

            byte[] pdfBytes = pdfGenerationService.generateReferralLetterPdf(referral);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            String filename = "Referral_Letter_" + referral.getPatient().getLastName() + "_" + referral.getReferralId() + ".pdf";
            headers.setContentDispositionFormData("attachment", filename); // For download
            // For inline view: headers.setContentDispositionFormData("inline", filename);
            headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");
            return ResponseEntity.ok().headers(headers).body(pdfBytes);

        } catch (DocumentException | IOException e) {
            // Log error
            e.printStackTrace(); // Replace with proper logging
            // In a real app, you'd redirect to an error page or return a proper error response
            // For simplicity here, re-throwing, but a user-friendly error is better.
             // This path is tricky for redirectAttributes as it's a direct byte stream response.
             // You might need a separate error handling mechanism or ensure this endpoint is called via JS
             // that can handle non-200 responses.
            throw new RuntimeException("Error generating PDF: " + e.getMessage(), e);
        } catch (EntityNotFoundException | AccessDeniedException | IllegalArgumentException e) {
             // These are already somewhat user-friendly messages, but might not be shown if an exception occurs during streaming
             // It's better if the frontend anticipates these via API error codes or specific error pages.
            throw new RuntimeException(e.getMessage(), e); // Or return ResponseEntity.status(HttpStatus.FORBIDDEN/NOT_FOUND).body(e.getMessage())
        }
    }

    @PostMapping("/referral/{referralId}/letter/email")
    public String emailReferralLetter(@PathVariable Long referralId,
                                      @RequestParam String recipientEmail, // Email of the patient or external doctor
                                      Authentication authentication,
                                      RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new AccessDeniedException("User not found."));
            Doctor currentDoctor = doctorService.findDoctorByEmail(currentUser.getEmail());
            if (currentDoctor == null) {
                 redirectAttributes.addFlashAttribute("errorMessage", "Doctor profile not found.");
                return "redirect:/doctor/dashboard"; // Or appropriate error view
            }

            Referral referral = referralService.getReferralById(referralId);
            if (referral == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Referral not found.");
                return "redirect:/doctor/dashboard";
            }

            if (!referral.getReferringDoctor().getDoctorId().equals(currentDoctor.getDoctorId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "You are not authorized to email this referral letter.");
                return "redirect:/doctor/dashboard";
            }

            if (referral.getReferralType() != ReferralType.EXTERNAL) {
                redirectAttributes.addFlashAttribute("errorMessage", "Referral letters can only be emailed for EXTERNAL referrals.");
                return "redirect:/doctor/dashboard";
            }

            byte[] pdfBytes = pdfGenerationService.generateReferralLetterPdf(referral);
            String filename = "Referral_Letter_" + referral.getPatient().getLastName() + "_" + referral.getReferralId() + ".pdf";
            
            String subject = "Medical Referral Letter for " + referral.getPatient().getFirstName() + " " + referral.getPatient().getLastName();
            String emailBody = "<p>Dear Recipient,</p>" +
                               "<p>Please find attached the medical referral letter for patient: <strong>" + referral.getPatient().getFirstName() + " " + referral.getPatient().getLastName() + "</strong>.</p>" +
                               "<p>This referral is from Dr. " + currentDoctor.getFirstName() + " " + currentDoctor.getLastName() + ".</p>" +
                               "<p>If you have any questions, please contact our clinic.</p>" +
                               "<p>Sincerely,<br/>Our Clinic</p>";

            emailService.sendEmailWithAttachment(recipientEmail, subject, emailBody, pdfBytes, filename, "application/pdf");
            
            referralService.markReferralLetterSent(referralId); // Update status

            redirectAttributes.addFlashAttribute("successMessage", "Referral letter successfully emailed to " + recipientEmail);

        } catch (DocumentException | IOException e) {
            e.printStackTrace(); // Log error
            redirectAttributes.addFlashAttribute("errorMessage", "Error generating or sending PDF: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace(); // Log error
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred: " + e.getMessage());
        }
        // Redirect back to a relevant page, perhaps the appointment details or doctor dashboard
        // Assuming the referral originated from an appointment, redirect to dashboard for now
        return "redirect:/doctor/dashboard"; 
    }
    
    
    @PostMapping("/appointments/{appointmentId}/findings")
    public String saveAppointmentFindingsAndReferral(
            @PathVariable Long appointmentId,
            @RequestParam String findings,
            // Parameters for INTERNAL_TO_SERVICE referral
            @RequestParam(name = "recommendedServiceIds", required = false) List<Long> recommendedServiceIds,
            // Parameters for new referral types
            @RequestParam(name = "referralType", required = false) String referralTypeStr,
            @RequestParam(name = "referredToInternalDoctorId", required = false) Long referredToInternalDoctorId,
            @RequestParam(name = "externalDoctorName", required = false) String externalDoctorName,
            @RequestParam(name = "externalDoctorSpecialization", required = false) String externalDoctorSpecialization,
            @RequestParam(name = "externalClinicName", required = false) String externalClinicName,
            @RequestParam(name = "externalClinicAddress", required = false) String externalClinicAddress,
            @RequestParam(name = "externalClinicContact", required = false) String externalClinicContact,
            @RequestParam(name = "reasonForReferral", required = false) String reasonForReferral,
            @RequestParam(name = "clinicalSummaryForReferral", required = false) String clinicalSummaryForReferral,
            // Old parameters (might be deprecated or integrated into new referral notes)
            @RequestParam(name = "doctorReferralNotes", required = false) String oldDoctorReferralNotes, // Legacy field, potentially merge into reasonForReferral
            @RequestParam(name = "alertStaffForBooking", required = false, defaultValue = "false") boolean alertStaffForBooking, // Role might diminish with new Referral entity
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            String email = authentication.getName();
            Doctor currentDoctor = doctorService.findDoctorByEmail(email);
            if (currentDoctor == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Unable to identify logged-in doctor.");
                return "redirect:/doctor/dashboard";
            }

            Appointment appointment = appointmentService.findById(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Appointment not found with ID: " + appointmentId));

            // Authorization Check: Ensure the logged-in doctor is the one assigned to this appointment.
            if (!appointment.getDoctor().getDoctorId().equals(currentDoctor.getDoctorId())) {
                 redirectAttributes.addFlashAttribute("errorMessage", "You are not authorized to modify this appointment.");
                return "redirect:/doctor/dashboard";
            }

            // Business Rule: Allow findings/referrals only for 'Confirmed' appointments.
            if (!"Confirmed".equalsIgnoreCase(appointment.getStatus())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Findings and referrals can only be processed for 'Confirmed' appointments. Current status: " + appointment.getStatus());
                return "redirect:/doctor/dashboard";
            }

            // 1. Update basic findings on the Appointment entity
            appointment.setDoctorFindings(findings);
            // Handle legacy doctorReferralNotes vs new reasonForReferral
            if (reasonForReferral != null && !reasonForReferral.isBlank()) {
                appointment.setDoctorReferralNotes(reasonForReferral); // Use new field if provided
            } else if (oldDoctorReferralNotes != null && !oldDoctorReferralNotes.isBlank()) {
                appointment.setDoctorReferralNotes(oldDoctorReferralNotes); // Fallback to old field
            }


            // 2. Process new structured Referral if referralType is provided
            if (referralTypeStr != null && !referralTypeStr.isBlank()) {
                ReferralType referralType = ReferralType.valueOf(referralTypeStr.toUpperCase());

                String summaryForReferral = (clinicalSummaryForReferral != null && !clinicalSummaryForReferral.isBlank())
                                            ? clinicalSummaryForReferral
                                            : findings; // Fallback to general findings if specific summary isn't given

                Referral createdReferral = referralService.createReferral( // Store the created referral
                        appointmentId,
                        appointment.getPatient().getPatientId(),
                        currentDoctor.getDoctorId(),
                        referralType,
                        referredToInternalDoctorId,
                        (referralType == ReferralType.INTERNAL_TO_SERVICE) ? recommendedServiceIds : null,
                        externalDoctorName,
                        externalDoctorSpecialization,
                        externalClinicName,
                        externalClinicAddress,
                        externalClinicContact,
                        reasonForReferral, // This is the main reason for the referral itself
                        summaryForReferral  // This is the clinical background
                );

                appointment.setInternalReferralStatus("REFERRAL_CREATED (" + referralType.toString().replace("_", " ") + ")"); // More descriptive
                appointment.setServiceRecommendationTimestamp(LocalDateTime.now()); // Update timestamp for any referral/recommendation
                appointment.setRequiresServiceBookingFollowUp(false); // The new Referral entity will manage its own workflow

                if (referralType == ReferralType.EXTERNAL && createdReferral != null) { 
                    appointment.setPrimaryExternalReferralId(createdReferral.getReferralId()); // Set the new field
                }


                // Clear old recommendedServices if new referral system is used
                if (referralType == ReferralType.INTERNAL_TO_SERVICE) {
                    // The services are now on the Referral.referredToServices.
                    // We might want to clear appointment.recommendedServices to avoid duplication/confusion.
                    appointment.getRecommendedServices().clear();
                }

                redirectAttributes.addFlashAttribute("successMessage", "Findings saved and Referral created successfully for appointment ID " + appointmentId + ".");

            } else if (recommendedServiceIds != null && !recommendedServiceIds.isEmpty()) {
                // 3. Fallback: Handle old style service recommendations if no explicit referralType, but services are selected
                List<com.clinic.appointment_system.model.Service> servicesToRecommend = serviceService.getServicesByIds(recommendedServiceIds);
                appointment.setRecommendedServices(servicesToRecommend);
                appointment.setServiceRecommendationTimestamp(LocalDateTime.now());
                if (alertStaffForBooking) {
                    appointment.setRequiresServiceBookingFollowUp(true);
                    appointment.setInternalReferralStatus("PENDING_STAFF_ACTION (Service Recommendation)");
                } else {
                    appointment.setInternalReferralStatus("SERVICES_RECOMMENDED");
                }
                 redirectAttributes.addFlashAttribute("successMessage", "Findings and service recommendations saved for appointment ID " + appointmentId + ".");
            } else {
                // 4. Just findings were saved, no referral or service recommendation
                redirectAttributes.addFlashAttribute("successMessage", "Findings saved successfully for appointment ID " + appointmentId + ".");
            }

            // 5. Save the originating appointment with any updates (findings, legacy referral fields, new referral status, primaryExternalReferralId)
            appointmentService.saveAppointment(appointment);

        } catch (IllegalArgumentException | IllegalStateException | EntityNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Authorization error: " + e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred: " + e.getClass().getSimpleName() + " - " + e.getMessage());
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