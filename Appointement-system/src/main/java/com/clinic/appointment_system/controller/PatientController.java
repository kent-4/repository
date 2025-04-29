package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.*;
import com.clinic.appointment_system.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class PatientController {

    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final EmailService emailService;
    private final ServiceService serviceService;
    private final ServiceAppointmentService serviceAppointmentService;

    @Autowired
    public PatientController(
            PatientService patientService,
            DoctorService doctorService,
            AppointmentService appointmentService,
            EmailService emailService,
            ServiceService serviceService,
            ServiceAppointmentService serviceAppointmentService) {
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.emailService = emailService;
        this.serviceService = serviceService;
        this.serviceAppointmentService = serviceAppointmentService;
    }



    // =======================
    // General Consultation Booking (Existing)
    // =======================
    
    @GetMapping("/book-appointment")
    public String showBookingForm(Model model) {
        model.addAttribute("appointment", new Appointment());
        model.addAttribute("patient", new Patient());
        model.addAttribute("doctors", doctorService.getAllDoctors());
        return "book-appointment";
    }

 // In the general consultation booking method
    @PostMapping("/book-appointment")
    public String bookAppointment(
            @ModelAttribute Patient patient,
            @RequestParam("doctorId") Long doctorId,
            @RequestParam("startTimestamp") LocalDateTime startTimestamp,
            @RequestParam("endTimestamp") LocalDateTime endTimestamp,
            @RequestParam("reason") String reason,
            Model model) {

        if (startTimestamp == null || endTimestamp == null) {
            model.addAttribute("error", "Please select a valid appointment date and time.");
            return "book-appointment";
        }
        
     // Check for past dates
        if (startTimestamp.isBefore(LocalDateTime.now())) {
            model.addAttribute("error", "You cannot book an appointment in the past.");
            return "book-appointment";
        }

        // Check if doctor is on day off
        DoctorAvailability availability = doctorService.getDoctorAvailability(doctorId).stream()
                .filter(slot -> slot.getStartTimestamp().equals(startTimestamp) && 
                              slot.getEndTimestamp().equals(endTimestamp))
                .findFirst()
                .orElse(null);

        if (availability != null && availability.isOffDay()) {
            model.addAttribute("error", "The doctor is not available on this date (day off).");
            return "book-appointment";
        }

        // This will either create new patient or return existing one
        Patient savedPatient = patientService.savePatient(patient);
        Doctor doctor = doctorService.getDoctorById(doctorId);

        // Rest of the method remains the same...
        DoctorAvailability selectedAvailability = doctorService.getDoctorAvailability(doctorId).stream()
                .filter(slot -> slot.getStartTimestamp().equals(startTimestamp) && slot.getEndTimestamp().equals(endTimestamp))
                .findFirst()
                .orElse(null);

        if (selectedAvailability == null) {
            model.addAttribute("error", "The selected time slot is not available. Please choose a different time.");
            return "book-appointment";
        }

        Appointment appointment = new Appointment();
        appointment.setDoctor(doctor);
        appointment.setAvailability(selectedAvailability);
        appointment.setAppointmentDate(startTimestamp);
        appointment.setPatient(savedPatient); // This will use existing patient if email exists
        appointment.setReason(reason);
        appointment.setStatus("Pending");

        appointmentService.saveAppointment(appointment);

        // Send confirmation email
        String subject = "Appointment Booking Request Received";
        String text = "Dear " + savedPatient.getFirstName() + ",\n\nYour appointment request has been received. We will confirm it shortly.";
        emailService.sendEmail(savedPatient.getEmail(), subject, text);

        return "booking-confirmation";
    }

    @GetMapping("/get-available-slots/{doctorId}")
    @ResponseBody
    public List<DoctorAvailability> getAvailableSlots(@PathVariable Long doctorId) {
        LocalDateTime now = LocalDateTime.now();
        return doctorService.getDoctorAvailability(doctorId).stream()
                .filter(slot -> slot.getStartTimestamp().isAfter(now)) // Filter out past dates
                .collect(Collectors.toList());
    }
    // =======================
    // Service Booking (New)
    // =======================

    @GetMapping("/book-service")
    public String showServiceBookingForm(Model model) {
        model.addAttribute("services", serviceService.getAllServices());
        model.addAttribute("serviceAppointment", new ServiceAppointment());
        return "book-service";
    }

 // In the service booking method
    @PostMapping("/book-service")
    public String bookService(
            @ModelAttribute ServiceAppointment serviceAppointment,
            @RequestParam("patientFirstName") String firstName,
            @RequestParam("patientLastName") String lastName,
            @RequestParam("patientPhoneNumber") String phoneNumber,
            @RequestParam("patientEmail") String email,
            @RequestParam("selectedServices") List<Long> selectedServiceIds,
            @RequestParam("appointmentDate") LocalDateTime appointmentDate) {

        // Create patient object
        Patient patient = new Patient();
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setPhoneNumber(phoneNumber);
        patient.setEmail(email);

        // This will either create new patient or return existing one
        Patient savedPatient = patientService.savePatient(patient);

        // Rest of the method remains the same...
        List<Service> selectedServices = serviceService.getAllServices()
                .stream()
                .filter(service -> selectedServiceIds.contains(service.getId()))
                .toList();

        serviceAppointment.setPatient(savedPatient); // This will use existing patient if email exists
        serviceAppointment.setServices(selectedServices);
        serviceAppointment.setAppointmentDate(appointmentDate);
        serviceAppointment.setStatus("Pending");

        serviceAppointmentService.createServiceAppointment(serviceAppointment);

        // Send confirmation email
        String serviceNames = selectedServices.stream()
                .map(Service::getName)
                .collect(Collectors.joining(", "));

        String subject = "Service Appointment Confirmation";
        String text = "Dear " + savedPatient.getFirstName() + ",\n\n" +
                "Your appointment for the following services has been received:\n" +
                serviceNames + "\n\n" +
                "Date: " + appointmentDate + "\n" +
                "Status: Pending Confirmation\n\n" +
                "Thank you for choosing our clinic.";

        emailService.sendEmail(savedPatient.getEmail(), subject, text);

        return "booking-confirmation";
    }
    
    @GetMapping("/api/patients")
    @ResponseBody
    public Patient getPatientByEmail(@RequestParam String email) {
        return patientService.getPatientByEmail(email);
    }
}
