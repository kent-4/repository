package com.clinic.appointment_system.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorAvailability;
import com.clinic.appointment_system.service.AppointmentService;
import com.clinic.appointment_system.service.DoctorService;

@Controller
@RequestMapping("/doctor")
public class DoctorController {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private DoctorService doctorService;

    @GetMapping("/dashboard")
    public String doctorDashboard(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String period,
            @RequestParam(required = false, defaultValue = "newest") String sort,
            @RequestParam(required = false) String search,
            Model model, 
            Authentication authentication) {
        
        // Get the doctor from the authenticated user
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);
        
        if (doctor == null) {
            return "redirect:/login";
        }
        
        // Get doctor's appointments with filters, search, and sorting
        List<Appointment> appointments = doctorService.getDoctorAppointments(
                doctor.getDoctorId(), status, period, sort, search);
        
        // Add attributes to the model
        model.addAttribute("appointments", appointments);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPeriod", period);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("searchTerm", search);
        
        return "doctor-dashboard";
    }

    // The rest of the controller methods remain the same

    @GetMapping("/availability")
    public String doctorAvailability(Model model, Authentication authentication) {
        // Get the doctor from the authenticated user
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);

        if (doctor == null) {
            return "redirect:/login";
        }

        // Fetch doctor's availability and off days
        List<DoctorAvailability> availability = doctorService.getDoctorAvailability(doctor.getDoctorId());
        List<DoctorAvailability> offDays = doctorService.getDoctorOffDays(doctor.getDoctorId());
        
        // Add attributes to the model
        model.addAttribute("availability", availability);
        model.addAttribute("offDays", offDays);
        
        return "doctor-availability";
    }

    @PostMapping("/availability")
    public String saveAvailability(@ModelAttribute DoctorAvailability availability, Authentication authentication) {
        // Get the doctor from the authenticated user
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);

        if (doctor == null) {
            return "redirect:/login";
        }

        // Set the doctor and save the availability
        availability.setDoctor(doctor);
        doctorService.saveDoctorAvailability(availability);
        
        return "redirect:/doctor/availability";
    }
    
    @PostMapping("/offday")
    public String setDoctorOffDay(@RequestParam("offDay") String offDay, Authentication authentication) {
        // Get the doctor from the authenticated user
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);

        if (doctor == null) {
            return "redirect:/login";
        }

        // Parse the date and save the off day
        LocalDate offDayDate = LocalDate.parse(offDay);
        LocalDateTime offDayDateTime = offDayDate.atStartOfDay();
        doctorService.saveDoctorOffDay(doctor.getDoctorId(), offDayDateTime);

        return "redirect:/doctor/availability";
    }
    
    @PostMapping("/appointments/{id}/confirm")
    public String confirmAppointment(@PathVariable("id") Long appointmentId) {
        // Confirm the appointment
        appointmentService.confirmAppointment(appointmentId);
        return "redirect:/doctor/dashboard";
    }
    
    @PostMapping("/appointments/{id}/done")
    public String markAppointmentDone(@PathVariable("id") Long appointmentId) {
        // Mark the appointment as done
        appointmentService.markAppointmentDone(appointmentId);
        return "redirect:/doctor/dashboard";
    }
}