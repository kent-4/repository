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
        return patientRepository.save(patient);
    }

    // Add other patient-related methods as needed
}