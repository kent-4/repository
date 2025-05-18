package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.repository.ServiceRepository;
import com.clinic.appointment_system.repository.StaffRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component // Or @Service
public class StaffService {

    @Autowired
    private StaffRepository staffRepository;

    @Autowired
    private ServiceRepository serviceRepository;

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
}