package com.clinic.appointment_system.service;

import com.clinic.appointment_system.dto.AdminAppointmentDTO;
import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.ServiceRepository;
import com.clinic.appointment_system.repository.StaffRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component // Or @Service
public class StaffService {

    @Autowired
    private StaffRepository staffRepository;

    @Autowired
    private ServiceRepository serviceRepository;
    
    @Autowired private AppointmentRepository appointmentRepository;

    @Transactional
    public void updateQualifiedServices(Long staffId, Set<Long> newServiceIds) {
        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new RuntimeException("Staff not found with ID: " + staffId));

        Set<Service> newQualifiedServices = new HashSet<>();
        if (newServiceIds != null && !newServiceIds.isEmpty()) {
            newQualifiedServices = newServiceIds.stream()
                    .map(id -> serviceRepository.findById(id)
                            .orElseThrow(() -> new RuntimeException("Service not found with ID: " + id)))
                    .collect(Collectors.toSet());
        }

        staff.setQualifiedServices(newQualifiedServices);
        staffRepository.save(staff);
    }
    
    public List<AdminAppointmentDTO> getPendingServiceReferrals() {
        List<String> pendingStatuses = List.of("Pending Staff Action", "Patient Contacted"); // Example statuses
        List<Appointment> referrals = appointmentRepository.findByInternalReferralStatusInOrderByServiceRecommendationTimestampDesc(pendingStatuses);
        // Or use: List<Appointment> referrals = appointmentRepository.findByRequiresServiceBookingFollowUpTrueOrderByServiceRecommendationTimestampDesc();
        return referrals.stream().map(AdminAppointmentDTO::new).collect(Collectors.toList());
    }

    @Transactional
    public Appointment updateInternalReferralStatus(Long appointmentId, String newStatus, User staffOrAdminUser) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new EntityNotFoundException("Appointment not found: " + appointmentId));

        // Add any authorization if needed (e.g. only staff/admin can update)
        appointment.setInternalReferralStatus(newStatus);
        if ("Services Booked".equals(newStatus) || "Patient Declined".equals(newStatus) || "Follow-up Complete".equals(newStatus)) {
            appointment.setRequiresServiceBookingFollowUp(false);
        }
        return appointmentRepository.save(appointment);
    }
}