package com.clinic.appointment_system.controller;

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
    // service querying
    // =======================
    
    

    
}