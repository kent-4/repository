package com.clinic.appointment_system.service;


import com.clinic.appointment_system.repository.ServiceRepository;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class ServiceService {

    @Autowired
    private ServiceRepository serviceRepository;

    // Get all services
    public List<com.clinic.appointment_system.model.Service> getAllServices() {
        return serviceRepository.findAll();
    }

    // Get service by ID
    
    
    public List<com.clinic.appointment_system.model.Service> getServicesByIds(List<Long> ids) {
            return serviceRepository.findAllById(ids);
         }

    // Save or update a service
    public void saveService(com.clinic.appointment_system.model.@Valid Service service) {
        serviceRepository.save(service);
    }

    // Delete a service
    public void deleteService(Long id) {
        serviceRepository.deleteById(id);
    }
}
