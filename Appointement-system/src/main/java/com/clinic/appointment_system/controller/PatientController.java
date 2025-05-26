// Path: Appointement-system/src/main/java/com/clinic/appointment_system/controller/PatientController.java
package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.dto.PatientReferralsResponseDTO;
import com.clinic.appointment_system.dto.ReferralApiDTO; // Import the new DTO
import com.clinic.appointment_system.model.*;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import com.clinic.appointment_system.service.*;
import jakarta.validation.constraints.NotNull; 

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes; 

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException; 
import lombok.Data; 

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// New Imports for Referral (already present)
// import com.clinic.appointment_system.model.Referral;
// import com.clinic.appointment_system.service.ReferralService;


@Controller
public class PatientController {

    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final EmailService emailService;
    private final ServiceService serviceService;
    private final ServiceAppointmentService serviceAppointmentService;
    private final ClinicSettingsService clinicSettingsService;
    private final ServiceAppointmentRepository serviceAppointmentRepository;
    private final AppointmentRepository appointmentRepository;
    private final ReferralService referralService; 

    private static final int MAX_SLOT_CAPACITY = 8; 

    @Autowired
    public PatientController(
            PatientService patientService,
            DoctorService doctorService,
            AppointmentService appointmentService,
            EmailService emailService,
            ServiceService serviceService,
            ServiceAppointmentService serviceAppointmentService,
            ClinicSettingsService clinicSettingsService, 
            ServiceAppointmentRepository serviceAppointmentRepository,
            AppointmentRepository appointmentRepository,
            ReferralService referralService) { 
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.emailService = emailService;
        this.serviceService = serviceService;
        this.serviceAppointmentService = serviceAppointmentService;
        this.clinicSettingsService = clinicSettingsService;
        this.serviceAppointmentRepository = serviceAppointmentRepository;
        this.appointmentRepository = appointmentRepository;
        this.referralService = referralService; 
    }
    
    @GetMapping("/api/patient/referrals-by-email")
    @ResponseBody
    public ResponseEntity<PatientReferralsResponseDTO> getPatientReferralsByEmail(@RequestParam String email) {
        Patient patient = patientService.getPatientByEmail(email);
        if (patient == null) {
            // Return an empty DTO or a specific response indicating patient not found
            return ResponseEntity.ok(new PatientReferralsResponseDTO(new ArrayList<>(), new ArrayList<>(), null, null));
        }

        List<Referral> pendingDoctorReferralsEntities = referralService.getPendingInternalDoctorReferralsForPatient(patient.getPatientId());
        List<Referral> pendingServiceReferralsEntities = referralService.getPendingInternalServiceReferralsForPatient(patient.getPatientId());

        // Map entities to DTOs
        List<ReferralApiDTO> pendingDoctorReferralsDTOs = pendingDoctorReferralsEntities.stream()
                .map(ReferralApiDTO::new)
                .collect(Collectors.toList());

        List<ReferralApiDTO> pendingServiceReferralsDTOs = pendingServiceReferralsEntities.stream()
                .map(ReferralApiDTO::new)
                .collect(Collectors.toList());

        PatientReferralsResponseDTO responseDTO = new PatientReferralsResponseDTO(
                pendingDoctorReferralsDTOs,
                pendingServiceReferralsDTOs,
                patient.getFirstName(),
                patient.getLastName()
        );
        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/book-appointment")
    public String showBookingForm(Model model, @RequestParam(name="patientEmail", required=false) String patientEmailForPrefill) {
        if (!model.containsAttribute("appointment")) {
             model.addAttribute("appointment", new Appointment());
        }
        Patient patientModel = new Patient(); 
        if (patientEmailForPrefill != null && !patientEmailForPrefill.isEmpty()) {
            Patient existingPatient = patientService.getPatientByEmail(patientEmailForPrefill);
            if (existingPatient != null) {
                patientModel = existingPatient; 
                // Fetch pending doctor referrals for this patient (entities)
                List<Referral> pendingDoctorReferralsEntities = referralService.getPendingInternalDoctorReferralsForPatient(existingPatient.getPatientId());
                // Map to DTOs for the template
                List<ReferralApiDTO> pendingDoctorReferralsDTOs = pendingDoctorReferralsEntities.stream()
                                                                    .map(ReferralApiDTO::new)
                                                                    .collect(Collectors.toList());
                model.addAttribute("pendingDoctorReferrals", pendingDoctorReferralsDTOs); // Pass DTOs to template
                
                model.addAttribute("prefilledPatientFirstName", existingPatient.getFirstName());
                model.addAttribute("prefilledPatientLastName", existingPatient.getLastName());
                model.addAttribute("prefilledPatientPhoneNumber", existingPatient.getPhoneNumber());
                model.addAttribute("prefilledPatientEmail", existingPatient.getEmail());
                if (existingPatient.getDateOfBirth() != null) {
                    model.addAttribute("prefilledDateOfBirth", existingPatient.getDateOfBirth().toString());
                }
            }
        }
        model.addAttribute("patient", patientModel); 
        model.addAttribute("doctors", doctorService.getAllDoctors());
        return "book-appointment";
    }

    @PostMapping("/book-appointment")
    public String bookAppointment(
            @ModelAttribute("patient") Patient patientDetailsFromForm, 
            @RequestParam("doctorId") Long doctorId,
            @RequestParam("startTimestamp") String startTimestampStr,
            @RequestParam("reason") String reason,
            @RequestParam(name = "dateOfBirth", required = false) String dateOfBirthStr, 
            @RequestParam(name = "fulfillingReferralId", required = false) Long fulfillingReferralId, 
            Model model, 
            RedirectAttributes redirectAttributes) {

        LocalDateTime startTimestamp;
        try {
             startTimestamp = LocalDateTime.parse(startTimestampStr);
        } catch (DateTimeParseException e) {
             redirectAttributes.addFlashAttribute("errorMessage", "Invalid appointment time selected.");
             redirectAttributes.addFlashAttribute("patient", patientDetailsFromForm);
             return "redirect:/book-appointment" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        if (doctorId == null || reason == null || reason.isBlank()) { 
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in all required fields for the appointment.");
            redirectAttributes.addFlashAttribute("patient", patientDetailsFromForm);
            return "redirect:/book-appointment" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        if (startTimestamp.isBefore(LocalDateTime.now())) {
             redirectAttributes.addFlashAttribute("errorMessage", "You cannot book an appointment in the past.");
             redirectAttributes.addFlashAttribute("patient", patientDetailsFromForm);
             return "redirect:/book-appointment" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
             redirectAttributes.addFlashAttribute("errorMessage", "Selected doctor not found.");
             redirectAttributes.addFlashAttribute("patient", patientDetailsFromForm);
             return "redirect:/book-appointment" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        long currentBookings = appointmentRepository.countByDoctorDoctorIdAndAppointmentDateExcludingCancelled(doctorId, startTimestamp);
        if (currentBookings >= MAX_SLOT_CAPACITY) {
             redirectAttributes.addFlashAttribute("errorMessage",
                 String.format("The selected time slot (%s) is now full. Please select a different time.",
                               startTimestamp.format(DateTimeFormatter.ofPattern("hh:mm a"))));
             redirectAttributes.addFlashAttribute("patient", patientDetailsFromForm);
             return "redirect:/book-appointment" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }
        
        if (dateOfBirthStr != null && !dateOfBirthStr.isEmpty()) {
            try {
                patientDetailsFromForm.setDateOfBirth(LocalDate.parse(dateOfBirthStr));
            } catch (DateTimeParseException e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Invalid date of birth format. Please use yyyy-MM-dd.");
                redirectAttributes.addFlashAttribute("patient", patientDetailsFromForm);
                return "redirect:/book-appointment" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
            }
        }


        Patient savedPatient = patientService.savePatient(patientDetailsFromForm);

        Appointment appointmentToSave = new Appointment();
        appointmentToSave.setDoctor(doctor);
        appointmentToSave.setAppointmentDate(startTimestamp);
        appointmentToSave.setPatient(savedPatient);
        appointmentToSave.setReason(reason);
        appointmentToSave.setStatus("Pending"); 

        Appointment createdAppointment;
        try {
            createdAppointment = appointmentService.saveAppointment(appointmentToSave);
        } catch (Exception e) {
             redirectAttributes.addFlashAttribute("errorMessage", "An error occurred while saving your appointment. Please try again.");
             redirectAttributes.addFlashAttribute("patient", patientDetailsFromForm);
             return "redirect:/book-appointment" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        if (fulfillingReferralId != null && createdAppointment != null && createdAppointment.getAppointmentId() != null) {
            try {
                referralService.linkBookingToReferral(fulfillingReferralId, createdAppointment, null);
                redirectAttributes.addFlashAttribute("infoMessage", "This appointment has been linked to your pending referral.");
            } catch (IllegalStateException ise) { 
                System.err.println("Error linking consultation booking to referral ID " + fulfillingReferralId + ": " + ise.getMessage());
                redirectAttributes.addFlashAttribute("warningMessage", 
                    "Appointment booked successfully, but it could not be linked to the selected referral: " + ise.getMessage() + 
                    " Please ensure you book with the doctor specified in the referral if you wish to fulfill it.");
            } catch (Exception e) { 
                System.err.println("Error linking consultation booking to referral ID " + fulfillingReferralId + ": " + e.getMessage());
                redirectAttributes.addFlashAttribute("warningMessage", "Appointment booked, but there was an issue linking it to your referral. Please contact support if needed.");
            }
        }

        try {
             String subject = "Appointment Booking Request Received";
             String text = "Dear " + savedPatient.getFirstName() + ",\n\nYour appointment request with Dr. " +
                          doctor.getLastName() + " on " +
                          startTimestamp.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a")) +
                          " has been received.\n\nReason: " + reason +
                          "\n\nWe will confirm it shortly.";
            emailService.sendEmail(savedPatient.getEmail(), subject, text);
        } catch (Exception e) {
            System.err.println("Error sending confirmation email for consultation: " + e.getMessage());
        }

        redirectAttributes.addFlashAttribute("successMessage", "Your appointment request has been submitted successfully! Check your email for confirmation.");
        return "redirect:/booking-confirmation";
    }


    @GetMapping("/book-service")
    public String showServiceBookingForm(Model model,
                                         @RequestParam(name = "consultationId", required = false) Long consultationId,
                                         @RequestParam(name = "patientEmail", required = false) String patientEmailForPrefill) {
        model.addAttribute("services", serviceService.getAllServices());
        
        ServiceAppointment serviceAppointmentModel = new ServiceAppointment();
        Patient patientModelForService = new Patient(); 

        Patient identifiedPatient = null;
        if (consultationId != null) {
            Appointment consultation = appointmentRepository.findById(consultationId).orElse(null);
            if (consultation != null && consultation.getPatient() != null) {
                identifiedPatient = consultation.getPatient();
                model.addAttribute("originatingConsultationId", consultationId);
                model.addAttribute("recommendedServicesNotes", consultation.getDoctorReferralNotes());
            }
        } else if (patientEmailForPrefill != null && !patientEmailForPrefill.isEmpty()) {
            identifiedPatient = patientService.getPatientByEmail(patientEmailForPrefill);
        }

        if (identifiedPatient != null) {
            patientModelForService = identifiedPatient; 
            List<Referral> pendingServiceReferralsEntities = referralService.getPendingInternalServiceReferralsForPatient(identifiedPatient.getPatientId());
            List<ReferralApiDTO> pendingServiceReferralsDTOs = pendingServiceReferralsEntities.stream()
                                                                .map(ReferralApiDTO::new)
                                                                .collect(Collectors.toList());
            model.addAttribute("pendingServiceReferrals", pendingServiceReferralsDTOs);
            
            model.addAttribute("prefilledPatientFirstName", identifiedPatient.getFirstName());
            model.addAttribute("prefilledPatientLastName", identifiedPatient.getLastName());
            model.addAttribute("prefilledPatientPhoneNumber", identifiedPatient.getPhoneNumber());
            model.addAttribute("prefilledPatientEmail", identifiedPatient.getEmail());
            if (identifiedPatient.getDateOfBirth() != null) {
                model.addAttribute("prefilledDateOfBirth", identifiedPatient.getDateOfBirth().toString());
            }
        }
        
        model.addAttribute("patientForServiceForm", patientModelForService); 
        model.addAttribute("serviceAppointment", serviceAppointmentModel); 
        return "book-service";
    }

    @PostMapping("/book-service")
    public String bookService(
            @ModelAttribute("patientForServiceForm") Patient patientDetailsFromForm,
            @RequestParam("selectedServices") List<Long> selectedServiceIds,
            @RequestParam("startTimestamp") String startTimestampStr,
            @RequestParam(name = "originatingConsultationId", required = false) Long originatingConsultationId,
            @RequestParam(name = "fulfillingReferralId", required = false) Long fulfillingReferralId, 
            RedirectAttributes redirectAttributes) {

        LocalDateTime serviceStartTimestamp;
        try {
            serviceStartTimestamp = LocalDateTime.parse(startTimestampStr);
        } catch (DateTimeParseException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid service time slot selected.");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }
        
        if (selectedServiceIds == null || selectedServiceIds.isEmpty() ||
            patientDetailsFromForm.getFirstName().isBlank() || 
            patientDetailsFromForm.getLastName().isBlank() || 
            patientDetailsFromForm.getPhoneNumber().isBlank() || 
            patientDetailsFromForm.getEmail().isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in all patient details and select at least one service.");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        if (serviceStartTimestamp.isBefore(LocalDateTime.now())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cannot book service appointments in the past.");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        DayOfWeek selectedDayOfWeek = serviceStartTimestamp.getDayOfWeek();
        ClinicSettings clinicHoursForDay = clinicSettingsService.getClinicHoursForDay(selectedDayOfWeek);

        if (clinicHoursForDay == null || clinicHoursForDay.getOpeningTime() == null || clinicHoursForDay.getClosingTime() == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "The clinic is closed on the selected day. Please choose another date.");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        LocalTime selectedTime = serviceStartTimestamp.toLocalTime();
        LocalTime clinicOpeningTime = clinicHoursForDay.getOpeningTime();
        LocalTime latestPossibleStartTime = clinicHoursForDay.getClosingTime().minusHours(ServiceAppointmentService.SERVICE_SLOT_DURATION_HOURS);

        if (selectedTime.isBefore(clinicOpeningTime) || selectedTime.isAfter(latestPossibleStartTime) ) {
             DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");
             redirectAttributes.addFlashAttribute("errorMessage",
                 "The selected time slot is outside of clinic operating hours (" +
                 clinicOpeningTime.format(timeFormatter) + " - " +
                 clinicHoursForDay.getClosingTime().format(timeFormatter) + ").");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        long currentBookingsForSlot = serviceAppointmentRepository.countActiveServicesForSlot(serviceStartTimestamp);
        if (currentBookingsForSlot >= ServiceAppointmentService.MAX_CONCURRENT_SERVICES_PER_SLOT) {
            redirectAttributes.addFlashAttribute("errorMessage", "The selected service slot is now full. Please select a different time.");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        Patient savedPatient = patientService.savePatient(patientDetailsFromForm);

        List<com.clinic.appointment_system.model.Service> servicesToBook = serviceService.getServicesByIds(selectedServiceIds);
        if (servicesToBook.isEmpty()) { 
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid service(s) selected or one or more services not found.");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }
        
        // CRITICAL: Check if all selected services are currently available
        for (com.clinic.appointment_system.model.Service service : servicesToBook) {
            if (!service.isAvailable()) {
                redirectAttributes.addFlashAttribute("errorMessage", "The service '" + service.getName() + "' is currently unavailable. Please remove it or try again later.");
                redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm); // Keep form data
                // It's tricky to re-select checkboxes here with a simple redirect.
                // For now, a general message and form data preservation.
                return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
            }
        }

        ServiceAppointment serviceAppointmentToSave = new ServiceAppointment();
        serviceAppointmentToSave.setPatient(savedPatient);
        serviceAppointmentToSave.setServices(servicesToBook);
        serviceAppointmentToSave.setAppointmentDate(serviceStartTimestamp);
        serviceAppointmentToSave.setStatus("Pending");
        if (originatingConsultationId != null) {
            serviceAppointmentToSave.setOriginatingConsultationId(originatingConsultationId);
        }

        ServiceAppointment createdServiceAppointment;
        try {
            createdServiceAppointment = serviceAppointmentService.createServiceAppointment(serviceAppointmentToSave);

            if (originatingConsultationId != null) { 
                Appointment consultation = appointmentRepository.findById(originatingConsultationId).orElse(null);
                if (consultation != null) {
                    consultation.setInternalReferralStatus("Services Booked"); 
                    consultation.setRequiresServiceBookingFollowUp(false); 
                    appointmentRepository.save(consultation);
                }
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error saving service appointment. Please try again.");
            redirectAttributes.addFlashAttribute("patientForServiceForm", patientDetailsFromForm);
            return "redirect:/book-service" + (patientDetailsFromForm.getEmail() != null ? "?patientEmail=" + patientDetailsFromForm.getEmail() : "");
        }

        if (fulfillingReferralId != null && createdServiceAppointment != null && createdServiceAppointment.getId() != null) {
            try {
                referralService.linkBookingToReferral(fulfillingReferralId, null, createdServiceAppointment);
                redirectAttributes.addFlashAttribute("infoMessage", "This service booking has been linked to your pending referral.");
            } catch (Exception e) {
                System.err.println("Error linking service booking to referral ID " + fulfillingReferralId + ": " + e.getMessage());
                redirectAttributes.addFlashAttribute("warningMessage", "Service booked, but there was an issue linking it to your referral. Please contact support if needed.");
            }
        }

        try {
            String serviceNamesStr = servicesToBook.stream()
                    .map(com.clinic.appointment_system.model.Service::getName)
                    .collect(Collectors.joining(", "));
            String subject = "Service Appointment Request Received";
            String text = "Dear " + savedPatient.getFirstName() + ",\n\n" +
                    "Your appointment request for the following service(s) has been received:\n" +
                    serviceNamesStr + "\n\n" +
                    "Date & Time: " + serviceStartTimestamp.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a")) + "\n" +
                    "Status: Pending Request\n\n" +
                    "We will confirm its availability shortly.\nThank you for choosing Our Clinic.";
            emailService.sendEmail(savedPatient.getEmail(), subject, text);
        } catch (Exception e) {
            System.err.println("Error sending service confirmation email: " + e.getMessage());
        }

        redirectAttributes.addFlashAttribute("successMessage", "Your service appointment request has been submitted successfully! We will notify you once confirmed. Check your email.");
        return "redirect:/booking-confirmation";
    }

    @GetMapping("/api/patients")
    @ResponseBody
    public Patient getPatientByEmail(@RequestParam String email) {
        return patientService.getPatientByEmail(email);
    }

    @GetMapping("/booking-confirmation")
    public String showBookingConfirmationPage(Model model) {
        return "booking-confirmation";
    }
}
