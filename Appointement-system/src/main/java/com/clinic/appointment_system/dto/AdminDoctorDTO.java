package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Doctor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AdminDoctorDTO {
    private Long doctorId;
    private String firstName;
    private String lastName;
    private String specialization;
    private String email; // Added email

    // Mapping constructor
    public AdminDoctorDTO(Doctor doctor) {
        this.doctorId = doctor.getDoctorId();
        this.firstName = doctor.getFirstName();
        this.lastName = doctor.getLastName();
        this.specialization = doctor.getSpecialization();
        this.email = doctor.getEmail();
    }
}