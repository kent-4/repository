package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Service; // Ensure correct import
import com.clinic.appointment_system.repository.ServiceRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component; // Use @Service or @Component consistently
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component // Or @Service
public class ServiceService {

    @Autowired
    private ServiceRepository serviceRepository;

    // Get all services (for admin purposes, might show all regardless of availability)
    public List<com.clinic.appointment_system.model.Service> getAllServices() {
        return serviceRepository.findAll();
    }

    // Get only available services (for patient booking)
    public List<com.clinic.appointment_system.model.Service> getAllAvailableServices() {
        return serviceRepository.findAll().stream()
                .filter(com.clinic.appointment_system.model.Service::isAvailable)
                .collect(Collectors.toList());
    }
    
    // Get service by ID
    public Optional<com.clinic.appointment_system.model.Service> getServiceById(Long id) {
        return serviceRepository.findById(id);
    }
    
    public List<com.clinic.appointment_system.model.Service> getServicesByIds(List<Long> ids) {
        return serviceRepository.findAllById(ids);
    }

    // Save or update a service (this will include the isAvailable field)
    @Transactional
    public void saveService(com.clinic.appointment_system.model.Service service) {
        serviceRepository.save(service);
    }
    
    // Method to specifically toggle availability
    @Transactional
    public com.clinic.appointment_system.model.Service toggleServiceAvailability(Long serviceId) {
        com.clinic.appointment_system.model.Service service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new RuntimeException("Service not found with ID: " + serviceId));
        service.setAvailable(!service.isAvailable());
        return serviceRepository.save(service);
    }


    // Delete a service
    @Transactional
    public void deleteService(Long id) {
        serviceRepository.deleteById(id);
    }
}