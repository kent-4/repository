package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Patient;
import com.clinic.appointment_system.repository.PatientRepository;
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
            return patientRepository.save(existingPatient);
            
        }
        return patientRepository.save(patient);
    }

    public Patient getPatientByEmail(String email) {
        return patientRepository.findByEmail(email);
    }
}