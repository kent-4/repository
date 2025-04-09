package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.dto.ServiceAppointmentDTO;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.service.ServiceAppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/service-appointments")
public class ServiceAppointmentController {

    @Autowired
    private ServiceAppointmentService serviceAppointmentService;

    @GetMapping
    public List<ServiceAppointmentDTO> getAllServiceAppointments() {
        return serviceAppointmentService.getAllServiceAppointments();
    }

    @PostMapping
    public ResponseEntity<ServiceAppointment> createServiceAppointment(@RequestBody ServiceAppointment serviceAppointment) {
        ServiceAppointment createdAppointment = serviceAppointmentService.createServiceAppointment(serviceAppointment);
        return ResponseEntity.ok(createdAppointment);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServiceAppointment> getServiceAppointmentById(@PathVariable Long id) {
        ServiceAppointment appointment = serviceAppointmentService.getServiceAppointmentById(id);
        return ResponseEntity.ok(appointment);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiceAppointment> updateServiceAppointment(@PathVariable Long id, @RequestBody ServiceAppointment serviceAppointment) {
        ServiceAppointment updatedAppointment = serviceAppointmentService.updateServiceAppointment(id, serviceAppointment);
        return ResponseEntity.ok(updatedAppointment);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteServiceAppointment(@PathVariable Long id) {
        serviceAppointmentService.deleteServiceAppointment(id);
        return ResponseEntity.noContent().build();
    }
    
    

    // New method to render the admin dashboard
    @GetMapping("/admin/dashboard")
    public String showAdminDashboard(Model model) {
        List<ServiceAppointmentDTO> bookedServices = serviceAppointmentService.getAllServiceAppointments();
        System.out.println("Number of booked services: " + bookedServices.size()); // Debugging statement
        model.addAttribute("bookedServices", bookedServices);
        return "admin-dashboard"; // Ensure this returns the correct view
    }
}
