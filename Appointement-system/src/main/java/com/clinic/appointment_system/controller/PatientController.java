// Path: Appointement-system/src/main/java/com/clinic/appointment_system/controller/PatientController.java
package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.*;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import com.clinic.appointment_system.service.*;
import jakarta.validation.constraints.NotNull; // Import NotNull

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes; // Import

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException; // Import
import lombok.Data;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class PatientController {

    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final EmailService emailService;
    private final ServiceService serviceService; // Keep for service booking
    private final ServiceAppointmentService serviceAppointmentService; // Keep for service booking
    @Autowired
    private ClinicSettingsService clinicSettingsService; // Inject ClinicSettingsService
    @Autowired
    private ServiceAppointmentRepository serviceAppointmentRepository;
	private AppointmentRepository appointmentRepository;
	 private static final int MAX_SLOT_CAPACITY = 8;

    @Autowired
    public PatientController(
            PatientService patientService,
            DoctorService doctorService,
            AppointmentService appointmentService,
            EmailService emailService,
            ServiceService serviceService,
            ServiceAppointmentService serviceAppointmentService,
            AppointmentRepository appointmentRepository) {
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.emailService = emailService;
        this.serviceService = serviceService;
        this.serviceAppointmentService = serviceAppointmentService;
        this.appointmentRepository = appointmentRepository;
    }

    // Show general consultation booking form (remains the same)
    @GetMapping("/book-appointment")
    public String showBookingForm(Model model) {
        // Add empty objects for form binding if not already present
        if (!model.containsAttribute("appointment")) {
             model.addAttribute("appointment", new Appointment());
        }
         if (!model.containsAttribute("patient")) {
            model.addAttribute("patient", new Patient());
        }
        model.addAttribute("doctors", doctorService.getAllDoctors());
        return "book-appointment";
    }

    // Refactored general consultation booking method
    @PostMapping("/book-appointment")
    public String bookAppointment(
            @ModelAttribute Patient patient, // Patient details from form
            @RequestParam("doctorId") Long doctorId,
            @RequestParam("startTimestamp") String startTimestampStr, // Receive as String first
            @RequestParam("reason") String reason,
            Model model,
            RedirectAttributes redirectAttributes) { // Use RedirectAttributes for messages

        LocalDateTime startTimestamp;
        try {
             // Parse the start timestamp string received from the form
             // It should be in a format parseable by LocalDateTime.parse, like ISO_LOCAL_DATE_TIME
             startTimestamp = LocalDateTime.parse(startTimestampStr);
        } catch (DateTimeParseException e) {
             redirectAttributes.addFlashAttribute("errorMessage", "Invalid appointment time selected.");
             redirectAttributes.addFlashAttribute("patient", patient); // Keep user input
             return "redirect:/book-appointment"; // Redirect back to form
        }


        // Basic Validation
        if (startTimestamp == null || doctorId == null || reason == null || reason.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in all required fields.");
            redirectAttributes.addFlashAttribute("patient", patient); // Keep user input
            return "redirect:/book-appointment";
        }

        // Check for past dates/times
        if (startTimestamp.isBefore(LocalDateTime.now())) {
             redirectAttributes.addFlashAttribute("errorMessage", "You cannot book an appointment in the past.");
             redirectAttributes.addFlashAttribute("patient", patient); // Keep user input
             return "redirect:/book-appointment";
        }

        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
             redirectAttributes.addFlashAttribute("errorMessage", "Selected doctor not found.");
             redirectAttributes.addFlashAttribute("patient", patient); // Keep user input
             return "redirect:/book-appointment";
        }

     // --- START OF MAJOR CHANGE ---
        // Removed the old block that called doctorService.getDoctorAvailableSlotsByDate()
        // and checked if the slot existed in the returned list.

        // <<<--- NEW CORE LOGIC: Directly Check Capacity --->>>
        // Check the current number of non-cancelled bookings for this specific time slot
        long currentBookings = appointmentRepository.countByDoctorDoctorIdAndAppointmentDateExcludingCancelled(doctorId, startTimestamp);

        // Compare count against the maximum allowed capacity
        // (Use the MAX_SLOT_CAPACITY defined earlier - constant, property, or doctor-specific)
        if (currentBookings >= MAX_SLOT_CAPACITY) {
             // If the slot is full, add an error message and redirect back
             redirectAttributes.addFlashAttribute("errorMessage",
                 String.format("The selected time slot (%s) is now full (%d/%d booked). Please select a different time.",
                               startTimestamp.format(DateTimeFormatter.ofPattern("hh:mm a")),
                               currentBookings,
                               MAX_SLOT_CAPACITY));
             redirectAttributes.addFlashAttribute("patient", patient); // Keep user input
             return "redirect:/book-appointment"; // Redirect back to the booking form
        }


        // Save or retrieve patient
        Patient savedPatient = patientService.savePatient(patient);

        // Create the appointment
        Appointment appointment = new Appointment();
        appointment.setDoctor(doctor);
        // We no longer link to a specific DoctorAvailability record
        // appointment.setAvailability(selectedAvailability); -> REMOVED
        appointment.setAppointmentDate(startTimestamp); // Store the exact start time
        appointment.setPatient(savedPatient);
        appointment.setReason(reason);
        appointment.setStatus("Pending"); // Default status

        try {
            appointmentService.saveAppointment(appointment);
        } catch (Exception e) {
             // Handle potential database errors
             redirectAttributes.addFlashAttribute("errorMessage", "An error occurred while saving your appointment. Please try again.");
             redirectAttributes.addFlashAttribute("patient", patient); // Keep user input
             return "redirect:/book-appointment";
        }


        // Send confirmation email
        try {
             String subject = "Appointment Booking Request Received";
             String text = "Dear " + savedPatient.getFirstName() + ",\n\nYour appointment request with Dr. " +
                          doctor.getLastName() + " on " +
                          startTimestamp.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a")) +
                          " has been received.\n\nReason: " + reason +
                          "\n\nWe will confirm it shortly.";
            emailService.sendEmail(savedPatient.getEmail(), subject, text);
        } catch (Exception e) {
            // Log email error but don't fail the booking confirmation page
            System.err.println("Error sending confirmation email: " + e.getMessage());
        }


         redirectAttributes.addFlashAttribute("successMessage", "Your appointment request has been submitted successfully! Check your email for confirmation.");
        return "redirect:/booking-confirmation"; // Redirect to a confirmation page
    }

    // This API endpoint might not be needed anymore as slots are fetched via DoctorApiController
    // Commenting out or removing if unused.
    /*
    @GetMapping("/get-available-slots/{doctorId}")
    @ResponseBody
    public List<DoctorAvailability> getAvailableSlots(@PathVariable Long doctorId) {
        // This logic is now handled in DoctorService.getDoctorAvailableSlotsByDate
        // and exposed via DoctorApiController
        // Consider removing this endpoint.
        LocalDateTime now = LocalDateTime.now();
        // Placeholder - replace with actual logic if kept, otherwise remove.
        return List.of();
    }
    */

    // =======================
    // Service Booking (Existing - No changes needed based on doctor schedule)
    // =======================

    @GetMapping("/book-service")
    public String showServiceBookingForm(Model model,
                                         @RequestParam(name = "consultationId", required = false) Long consultationId,
                                         @RequestParam(name = "patientEmail", required = false) String patientEmail) {
        model.addAttribute("services", serviceService.getAllServices());
        ServiceAppointment serviceAppointment = new ServiceAppointment();
        Patient patientToPrefill = null;

        if (consultationId != null) {
            Appointment consultation = appointmentRepository.findById(consultationId).orElse(null);
            if (consultation != null) {
                model.addAttribute("originatingConsultationId", consultationId);
                model.addAttribute("recommendedServicesNotes", consultation.getDoctorReferralNotes());
                if (consultation.getPatient() != null) {
                    patientToPrefill = consultation.getPatient();
                }
            }
        } else if (patientEmail != null) { // Fallback to patientEmail if consultationId is not present
            patientToPrefill = patientService.getPatientByEmail(patientEmail);
        }

        if (patientToPrefill != null) {
            serviceAppointment.setPatient(patientToPrefill); // Set the patient object
            model.addAttribute("prefilledPatientFirstName", patientToPrefill.getFirstName());
            model.addAttribute("prefilledPatientLastName", patientToPrefill.getLastName());
            model.addAttribute("prefilledPatientPhoneNumber", patientToPrefill.getPhoneNumber());
            model.addAttribute("prefilledPatientEmail", patientToPrefill.getEmail());
             if (patientToPrefill.getDateOfBirth() != null) { // Pre-fill DoB if available
                model.addAttribute("prefilledDateOfBirth", patientToPrefill.getDateOfBirth().toString());
            }
        }

        model.addAttribute("serviceAppointment", serviceAppointment); // This object is for form binding by Thymeleaf if needed for other fields.
        return "book-service";
    }

    @PostMapping("/book-service")
    public String bookService(
            @RequestParam("patientFirstName") String firstName,
            @RequestParam("patientLastName") String lastName,
            @RequestParam("patientPhoneNumber") String phoneNumber,
            @RequestParam("patientEmail") String email,
            @RequestParam(name = "dateOfBirth", required = false) String dateOfBirthStr,
            @RequestParam("selectedServices") List<Long> selectedServiceIds,
            @RequestParam("startTimestamp") String startTimestampStr,
            @RequestParam(name = "originatingConsultationId", required = false) Long originatingConsultationId, // New param
            RedirectAttributes redirectAttributes) {

        LocalDateTime serviceStartTimestamp;
        try {
            serviceStartTimestamp = LocalDateTime.parse(startTimestampStr);
        } catch (DateTimeParseException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid service time slot selected.");
            // Add patient details back to form if needed
            return "redirect:/book-service";
        }
        
        

        // Basic validation (selectedServices and patient details)
        if (selectedServiceIds == null || selectedServiceIds.isEmpty() ||
            firstName.isBlank() || lastName.isBlank() || phoneNumber.isBlank() || email.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in all patient details and select at least one service.");
            return "redirect:/book-service";
        }
        
        LocalDate dateOfBirth = null;
        if (dateOfBirthStr != null && !dateOfBirthStr.isEmpty()) {
            try {
                dateOfBirth = LocalDate.parse(dateOfBirthStr); // Expects yyyy-MM-dd
            } catch (DateTimeParseException e) {
                // Handle invalid date format, e.g., add error to redirectAttributes
                redirectAttributes.addFlashAttribute("errorMessage", "Invalid date of birth format. Please use YYYY-MM-DD.");
                // Add other form fields back to redirectAttributes if needed
                return "redirect:/book-service";
            }
        }

        // Check past date for the slot
        if (serviceStartTimestamp.isBefore(LocalDateTime.now())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cannot book service appointments in the past.");
            return "redirect:/book-service";
        }

        // --- VALIDATE AGAINST CLINIC OPERATING HOURS & SLOT CAPACITY ---
        DayOfWeek selectedDayOfWeek = serviceStartTimestamp.getDayOfWeek();
        ClinicSettings clinicHoursForDay = clinicSettingsService.getClinicHoursForDay(selectedDayOfWeek);

        if (clinicHoursForDay == null || clinicHoursForDay.getOpeningTime() == null || clinicHoursForDay.getClosingTime() == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "The clinic is closed on the selected day. Please choose another date.");
            return "redirect:/book-service";
        }

        LocalTime selectedTime = serviceStartTimestamp.toLocalTime();
        LocalTime clinicOpeningTime = clinicHoursForDay.getOpeningTime();
        // Assuming SERVICE_SLOT_DURATION_HOURS = 1 for closing time check
        LocalTime latestPossibleStartTime = clinicHoursForDay.getClosingTime().minusHours(ServiceAppointmentService.SERVICE_SLOT_DURATION_HOURS);


        if (selectedTime.isBefore(clinicOpeningTime) || selectedTime.isAfter(latestPossibleStartTime) ) {
             DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");
             redirectAttributes.addFlashAttribute("errorMessage",
                 "The selected time slot is outside of clinic operating hours (" +
                 clinicOpeningTime.format(timeFormatter) + " - " +
                 clinicHoursForDay.getClosingTime().format(timeFormatter) + ").");
             return "redirect:/book-service";
        }

        // Re-check slot capacity at the time of booking
        long currentBookingsForSlot = serviceAppointmentRepository.countActiveServicesForSlot(serviceStartTimestamp);
        if (currentBookingsForSlot >= ServiceAppointmentService.MAX_CONCURRENT_SERVICES_PER_SLOT) {
            redirectAttributes.addFlashAttribute("errorMessage", "The selected service slot is now full. Please select a different time.");
            return "redirect:/book-service";
        }
        // --- END OF VALIDATION ---

        Patient patient = new Patient();
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setPhoneNumber(phoneNumber);
        patient.setEmail(email);
        patient.setDateOfBirth(dateOfBirth); 
        Patient savedPatient = patientService.savePatient(patient);

        List<com.clinic.appointment_system.model.Service> selectedServicesList = serviceService.getAllServices()
                .stream()
                .filter(service -> selectedServiceIds.contains(service.getId()))
                .toList();

        if (selectedServicesList.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid service selected.");
            return "redirect:/book-service";
        }

        ServiceAppointment serviceAppointment = new ServiceAppointment(); // Create instance here
        serviceAppointment.setPatient(savedPatient);
        serviceAppointment.setServices(selectedServicesList);
        serviceAppointment.setAppointmentDate(serviceStartTimestamp); // Set the validated start timestamp
        serviceAppointment.setStatus("Pending");

        if (originatingConsultationId != null) {
            serviceAppointment.setOriginatingConsultationId(originatingConsultationId);
        }

        try {
            ServiceAppointment createdServiceAppointment = serviceAppointmentService.createServiceAppointment(serviceAppointment);

            // If it was from a referral, update the original consultation status
            if (originatingConsultationId != null) {
                Appointment consultation = appointmentRepository.findById(originatingConsultationId).orElse(null);
                if (consultation != null) {
                    consultation.setInternalReferralStatus("Services Booked"); // Or "Services Booked by Patient/Staff"
                    consultation.setRequiresServiceBookingFollowUp(false); // Follow-up is now handled by this new service booking
                    appointmentRepository.save(consultation);
                }
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error saving service appointment. Please try again.");
            // Consider logging e.getMessage() or e.printStackTrace() for debugging
            return "redirect:/book-service";
        }

        // Send confirmation email logic (remains similar)
        try {
            String serviceNames = selectedServicesList.stream()
                    .map(com.clinic.appointment_system.model.Service::getName)
                    .collect(Collectors.joining(", "));
            String subject = "Service Appointment Request Received";
            String text = "Dear " + savedPatient.getFirstName() + ",\n\n" +
                    "Your appointment request for the following service(s) has been received:\n" +
                    serviceNames + "\n\n" +
                    "Date & Time: " + serviceStartTimestamp.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a")) + "\n" +
                    "Status: Pending Request\n\n" +
                    "We will confirm its availability shortly.\nThank you for choosing our clinic.";
            emailService.sendEmail(savedPatient.getEmail(), subject, text);
        } catch (Exception e) {
            System.err.println("Error sending service confirmation email: " + e.getMessage());
        }

        redirectAttributes.addFlashAttribute("successMessage", "Your service appointment request has been submitted successfully! We will notify you once confirmed. Check your email.");
        return "redirect:/booking-confirmation";
    }

    // API to get patient details by email (remains the same)
    @GetMapping("/api/patients")
    @ResponseBody
    public Patient getPatientByEmail(@RequestParam String email) {
        return patientService.getPatientByEmail(email);
    }

     // Add a simple GET mapping for the confirmation page
    @GetMapping("/booking-confirmation")
    public String showBookingConfirmationPage(Model model) {
        // You can retrieve messages from RedirectAttributes if needed,
        // but usually, they are displayed directly on the target page.
        // Example: model.addAttribute("message", model.getAttribute("successMessage"));
        return "booking-confirmation"; // Name of the Thymeleaf template
    }
}