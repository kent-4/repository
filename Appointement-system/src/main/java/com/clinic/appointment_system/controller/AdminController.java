package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.service.AdminService;
import com.clinic.appointment_system.service.ServiceAppointmentService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Autowired
    private ServiceAppointmentService serviceAppointmentService;

    // =======================
    // Clinic Settings Management
    // =======================

    @GetMapping("/settings")
    public String showSettingsPage(Model model) {
        model.addAttribute("settings", adminService.getAllSettings());
        return "admin-settings";
    }

    @PostMapping("/settings/update")
    public String updateSettings(@ModelAttribute("settings") List<com.clinic.appointment_system.model.ClinicSettings> settings) {
        adminService.saveSettings(settings);
        return "redirect:/admin/settings?success";
    }

    @PostMapping("/admin/settings/save")
    public String saveClinicSettings(@RequestParam("ids") List<Long> ids,
                                     @RequestParam("days") List<String> days,
                                     @RequestParam("openingTimes") List<String> openingTimes,
                                     @RequestParam("closingTimes") List<String> closingTimes) {

        adminService.saveClinicSettings(ids, days, openingTimes, closingTimes);
        return "redirect:/admin/dashboard?success";
    }

    // =======================
    // Service Management
    // =======================

    @GetMapping("/admin/services")
    public String showServiceManagement(Model model) {
        model.addAttribute("services", adminService.getAllServices());
        model.addAttribute("service", new Service());
        return "admin-services";
    }

    @PostMapping("/admin/services/add")
    public String addService(@Valid @ModelAttribute Service service, BindingResult result) {
        if (!adminService.saveService(service, result)) {
            return "redirect:/admin/services?error";
        }
        return "redirect:/admin/dashboard?success";
    }

    @PostMapping("/admin/services/update")
    public String updateService(@Valid @ModelAttribute Service service, BindingResult result) {
        if (!adminService.saveService(service, result)) {
            return "redirect:/admin/services?error";
        }
        return "redirect:/admin/services?updated";
    }

    @GetMapping("/admin/services/delete/{id}")
    public String deleteService(@PathVariable Long id) {
        adminService.deleteService(id);
        return "redirect:/admin/services?deleted";
    }

    // =======================
    // Appointment Management
    // =======================

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        // Get appointments and add to model
        model.addAttribute("appointments", adminService.getAllAppointments());
        
        // Get doctors and add to model
        model.addAttribute("doctors", adminService.getAllDoctors());

        // Get services and add to model
        model.addAttribute("services", adminService.getAllServices());

        // Get settings and add to model
        model.addAttribute("settings", adminService.getAllSettings());

        // Get booked services and add to model
        
        model.addAttribute("pendingAppointments", adminService.getPendingAppointments());
        model.addAttribute("confirmedAppointments", adminService.getConfirmedAppointments());
        model.addAttribute("doneAppointments", adminService.getDoneAppointments());
        
        model.addAttribute("bookedServices", serviceAppointmentService.getAllServiceAppointments());
        
        model.addAttribute("pendingServices", serviceAppointmentService.getPendingServiceAppointments());
        
        model.addAttribute("confirmedServices", serviceAppointmentService.getConfirmedServiceAppointments());
        
        model.addAttribute("doneServices", serviceAppointmentService.getDoneServiceAppointments());
        
        

        return "admin-dashboard";
    }

    @GetMapping("/admin/service-appointments/confirm/{id}")
    public String confirmServiceAppointment(@PathVariable Long id) {
        serviceAppointmentService.confirmAppointment(id);
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/admin/service-appointments/cancel/{id}")
    public String cancelServiceAppointment(@PathVariable Long id) {
        serviceAppointmentService.cancelAppointment(id);
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/admin/service-appointments/done/{id}")
    public String markServiceAppointmentDone(@PathVariable Long id) {
        serviceAppointmentService.markAppointmentDone(id);
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/admin/confirm/{id}")
    public String confirmAppointment(@PathVariable Long id) {
        adminService.confirmAppointment(id);
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/admin/cancel/{id}")
    public String cancelAppointment(@PathVariable Long id) {
        adminService.cancelAppointment(id);
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/admin/done/{id}")
    public String markAppointmentDone(@PathVariable Long id) {
        adminService.markAppointmentDone(id); // Assuming you have this in your service
    return "redirect:/admin/dashboard";
}

    @GetMapping("/admin/add-doctor")
    public String showAddDoctorForm(Model model) {
        model.addAttribute("doctor", new Doctor());
        return "add-doctor";
    }

    @PostMapping("/admin/add-doctor")
    public String addDoctor(@Valid @ModelAttribute Doctor doctor,
                            @RequestParam("password") String password,
                            BindingResult bindingResult, 
                            HttpServletRequest request) {
                            
        if (!adminService.addDoctor(doctor, password, bindingResult, request)) {
            return "add-doctor";
        }
        return "signup-success";
    }

    @GetMapping("/admin/add-admin")
    public String showAddAdminForm(Model model) {
        model.addAttribute("user", new User());
        return "add-admin";
    }

    @PostMapping("/admin/add-admin")
    public String addAdmin(@Valid @ModelAttribute User user, BindingResult bindingResult) {
        if (!adminService.addAdmin(user, bindingResult)) {
            return "add-admin";
        }
        return "redirect:/admin/dashboard";
    }
    
    // =======================
    // Appointment querying
    // =======================
    
 // Add new endpoints for comprehensive filtering
    
    @GetMapping("/admin/appointments/filter-advanced")
    public String advancedFilterAppointments(
            @RequestParam(value = "startDate", required = false) String startDateStr,
            @RequestParam(value = "endDate", required = false) String endDateStr,
            @RequestParam(value = "doctorId", required = false) Long doctorId,
            @RequestParam(value = "status", required = false) String status,
            Model model) {
        
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            
            // Default to a month range if no dates provided
            LocalDateTime startDate;
            if (startDateStr == null || startDateStr.isEmpty()) {
                startDate = LocalDateTime.now().minusDays(30);
            } else {
                startDate = LocalDate.parse(startDateStr, formatter).atStartOfDay();
            }
            
            LocalDateTime endDate;
            if (endDateStr == null || endDateStr.isEmpty()) {
                endDate = LocalDateTime.now().plusDays(30);
            } else {
                endDate = LocalDate.parse(endDateStr, formatter).plusDays(1).atStartOfDay().minusSeconds(1);
            }
            
            // Get filtered appointments
            List<Appointment> filteredAppointments = adminService.getAppointmentsWithFilters(
                startDate, endDate, doctorId, status);
            
            model.addAttribute("filteredAppointments", filteredAppointments);
            model.addAttribute("startDate", startDateStr);
            model.addAttribute("endDate", endDateStr);
            model.addAttribute("selectedDoctorId", doctorId);
            model.addAttribute("selectedStatus", status);
            
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error filtering appointments: " + e.getMessage());
            return "redirect:/admin/dashboard?error=filterError";
        }
        
        // Add doctors for dropdown
        model.addAttribute("doctors", adminService.getAllDoctors());
        
        // Add standard dashboard data
        model.addAttribute("appointments", adminService.getAllAppointments());
        model.addAttribute("services", adminService.getAllServices());
        model.addAttribute("settings", adminService.getAllSettings());
        
        return "admin-appointments-filtered";
    }
    
    @GetMapping("/admin/appointments/today")
    public String todaysAppointments(Model model) {
        model.addAttribute("appointments", adminService.getTodaysAppointments());
        model.addAttribute("pageTitle", "Today's Appointments");
        
        // Add other necessary data
        model.addAttribute("doctors", adminService.getAllDoctors());
        model.addAttribute("services", adminService.getAllServices());
        
        return "admin-appointments";
    }
    
    @GetMapping("/admin/appointments/this-week")
    public String thisWeekAppointments(Model model) {
        model.addAttribute("appointments", adminService.getCurrentWeekAppointments());
        model.addAttribute("pageTitle", "This Week's Appointments");
        
        // Add other necessary data
        model.addAttribute("doctors", adminService.getAllDoctors());
        model.addAttribute("services", adminService.getAllServices());
        
        return "admin-appointments";
    }
    
    @GetMapping("/admin/appointments/by-month")
    public String appointmentsByMonth(
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "month", required = false) Integer month,
            Model model) {
        
        // Default to current year and month if not specified
        if (year == null) {
            year = LocalDateTime.now().getYear();
        }
        
        if (month == null) {
            month = LocalDateTime.now().getMonthValue();
        }
        
        List<Appointment> appointments = adminService.getAppointmentsByMonth(year, month);
        
        model.addAttribute("appointments", appointments);
        model.addAttribute("pageTitle", "Appointments for " + month + "/" + year);
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        
        // Add other necessary data
        model.addAttribute("doctors", adminService.getAllDoctors());
        model.addAttribute("services", adminService.getAllServices());
        
        return "admin-appointments";
    }
    
    @GetMapping("/admin/appointments/by-doctor")
    public String appointmentsByDoctor(
            @RequestParam("doctorId") Long doctorId,
            @RequestParam(value = "date", required = false) String dateStr,
            Model model) {
        
        LocalDateTime date;
        if (dateStr == null || dateStr.isEmpty()) {
            date = LocalDateTime.now();
        } else {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            date = LocalDate.parse(dateStr, formatter).atStartOfDay();
        }
        
        List<Appointment> appointments = adminService.getDoctorAppointmentsByDate(doctorId, date);
        
        model.addAttribute("appointments", appointments);
        model.addAttribute("selectedDate", dateStr != null ? dateStr : LocalDate.now().toString());
        model.addAttribute("selectedDoctorId", doctorId);
        
        // Find the selected doctor's name
        model.addAttribute("doctors", adminService.getAllDoctors());
        model.addAttribute("services", adminService.getAllServices());
        
        return "admin-doctor-appointments";
    }

    
}