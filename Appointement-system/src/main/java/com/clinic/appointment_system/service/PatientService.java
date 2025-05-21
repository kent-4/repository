package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Patient;
import com.clinic.appointment_system.repository.PatientRepository;

import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PatientService {

    @Autowired
    private PatientRepository patientRepository;

    public Patient savePatient(Patient patient) {
        // Check if patient with this email already exists
        Patient existingPatient = patientRepository.findByEmail(patient.getEmail());
        
        if (existingPatient != null) {
            // Return existing patient without updating (or update if needed)
            
            
            // Alternatively, if you want to update existing patient details:
            
            existingPatient.setFirstName(patient.getFirstName());
            existingPatient.setLastName(patient.getLastName());
            existingPatient.setPhoneNumber(patient.getPhoneNumber());
            if (patient.getDateOfBirth() != null) {
                existingPatient.setDateOfBirth(patient.getDateOfBirth());
            }
            return patientRepository.save(existingPatient);
            
        }
        return patientRepository.save(patient);
    }

    public Patient getPatientByEmail(String email) {
        return patientRepository.findByEmail(email);
    }
    
    /**
     * Searches for patients based on a search term (name or email).
     * @param searchTerm The term to search for.
     * @return A list of matching patients.
     */
    public List<Patient> searchPatients(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return patientRepository.searchPatients(searchTerm.trim());
    }

    public Patient getPatientById(Long patientId) {
        return patientRepository.findById(patientId).orElse(null);
    }
}