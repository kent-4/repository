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
    public String doctorDashboard(Model model) {
        List<Appointment> appointments = appointmentService.findAll();
        model.addAttribute("appointments", appointments);
        return "doctor-dashboard";
    }

    @GetMapping("/availability")
    public String doctorAvailability(Model model, Authentication authentication) {
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);

        if (doctor == null) {
            return "redirect:/doctor/dashboard";
        }

        // Fetch all availability for the doctor
        List<DoctorAvailability> availability = doctorService.getDoctorAvailability(doctor.getDoctorId());
        model.addAttribute("availability", availability);
        
        // Fetch off days for the doctor
        List<DoctorAvailability> offDays = doctorService.getDoctorOffDays(doctor.getDoctorId());
        model.addAttribute("offDays", offDays);
        
        return "doctor-availability";
    }

    @PostMapping("/availability")
    public String saveAvailability(@ModelAttribute DoctorAvailability availability, Authentication authentication) {
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);

        if (doctor == null) {
            return "redirect:/doctor/dashboard";
        }

        availability.setDoctor(doctor);
        doctorService.saveDoctorAvailability(availability);
        return "redirect:/doctor/availability";
    }
    
    @PostMapping("/offday")
    public String setDoctorOffDay(@RequestParam("offDay") String offDay, Authentication authentication) {
        String email = authentication.getName();
        Doctor doctor = doctorService.findDoctorByEmail(email);

        if (doctor == null) {
            return "redirect:/doctor/dashboard";
        }

        // Parse as LocalDate first, then convert to LocalDateTime
        LocalDate offDayDate = LocalDate.parse(offDay);
        LocalDateTime offDayDateTime = offDayDate.atStartOfDay();
        
        doctorService.saveDoctorOffDay(doctor.getDoctorId(), offDayDateTime);

        return "redirect:/doctor/availability";
    }

}