// Path: Appointement-system/src/main/java/com/clinic/appointment_system/controller/PatientController.java
package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.*;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.service.*;
import jakarta.validation.constraints.NotNull; // Import NotNull

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes; // Import

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    public String showServiceBookingForm(Model model) {
        model.addAttribute("services", serviceService.getAllServices());
        model.addAttribute("serviceAppointment", new ServiceAppointment());
        return "book-service";
    }

    @PostMapping("/book-service")
    public String bookService(
            @ModelAttribute ServiceAppointment serviceAppointment,
            @RequestParam("patientFirstName") String firstName,
            @RequestParam("patientLastName") String lastName,
            @RequestParam("patientPhoneNumber") String phoneNumber,
            @RequestParam("patientEmail") String email,
            @RequestParam("selectedServices") List<Long> selectedServiceIds,
            @RequestParam("appointmentDate") LocalDateTime appointmentDate, // Changed name for clarity
            RedirectAttributes redirectAttributes) { // Use RedirectAttributes

        // Basic validation
         if (appointmentDate == null || selectedServiceIds == null || selectedServiceIds.isEmpty()) {
             redirectAttributes.addFlashAttribute("errorMessage", "Please select at least one service and a valid date/time.");
             // Add patient details back if needed
            return "redirect:/book-service";
        }

        // Check past date
         if (appointmentDate.isBefore(LocalDateTime.now())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cannot book service appointments in the past.");
             // Add patient details back if needed
            return "redirect:/book-service";
        }


        // Create patient object
        Patient patient = new Patient();
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setPhoneNumber(phoneNumber);
        patient.setEmail(email);

        // Save or retrieve patient
        Patient savedPatient = patientService.savePatient(patient);

        // Fetch selected services
        List<Service> selectedServices = serviceService.getAllServices()
                .stream()
                .filter(service -> selectedServiceIds.contains(service.getId()))
                .toList(); // Use toList() for immutability

         if (selectedServices.isEmpty()) {
             redirectAttributes.addFlashAttribute("errorMessage", "Invalid service selected.");
              // Add patient details back if needed
             return "redirect:/book-service";
        }


        serviceAppointment.setPatient(savedPatient);
        serviceAppointment.setServices(selectedServices);
        serviceAppointment.setAppointmentDate(appointmentDate);
        serviceAppointment.setStatus("Pending");

         try {
            serviceAppointmentService.createServiceAppointment(serviceAppointment);
        } catch (Exception e) {
             redirectAttributes.addFlashAttribute("errorMessage", "Error saving service appointment. Please try again.");
            // Add patient details back if needed
            return "redirect:/book-service";
        }


        // Send confirmation email
         try {
            String serviceNames = selectedServices.stream()
                    .map(Service::getName)
                    .collect(Collectors.joining(", "));

            String subject = "Service Appointment Confirmation";
            String text = "Dear " + savedPatient.getFirstName() + ",\n\n" +
                    "Your appointment request for the following service(s) has been received:\n" +
                    serviceNames + "\n\n" +
                    "Date & Time: " + appointmentDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a")) + "\n" +
                    "Status: Pending Confirmation\n\n" +
                    "Thank you for choosing our clinic.";

            emailService.sendEmail(savedPatient.getEmail(), subject, text);
        } catch (Exception e) {
             System.err.println("Error sending service confirmation email: " + e.getMessage());
        }


         redirectAttributes.addFlashAttribute("successMessage", "Your service appointment request has been submitted successfully! Check your email for confirmation.");
         return "redirect:/booking-confirmation"; // Redirect to a general confirmation page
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