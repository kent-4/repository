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

        Patient savedPatient = patientService.savePatient(patient);
        Doctor doctor = doctorService.getDoctorById(doctorId);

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
        appointment.setPatient(savedPatient);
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
        return doctorService.getDoctorAvailability(doctorId);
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

    @PostMapping("/book-service")
    public String bookService(
            @ModelAttribute ServiceAppointment serviceAppointment,
            @RequestParam("patientFirstName") String firstName,
            @RequestParam("patientLastName") String lastName,
            @RequestParam("patientPhoneNumber") String phoneNumber,
            @RequestParam("patientEmail") String email,
            @RequestParam("selectedServices") List<Long> selectedServiceIds,
            @RequestParam("appointmentDate") LocalDateTime appointmentDate) {

        // Save patient details
        Patient patient = new Patient();
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setPhoneNumber(phoneNumber);
        patient.setEmail(email);
        Patient savedPatient = patientService.savePatient(patient);

        // Get selected services
        List<Service> selectedServices = serviceService.getAllServices()
                .stream()
                .filter(service -> selectedServiceIds.contains(service.getId()))
                .toList();

        // Save appointment using the existing method
        serviceAppointment.setPatient(savedPatient);
        serviceAppointment.setServices(selectedServices);
        serviceAppointment.setAppointmentDate(appointmentDate);
        serviceAppointment.setStatus("Pending");

        serviceAppointmentService.createServiceAppointment(serviceAppointment); // Updated to use createServiceAppointment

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
}
