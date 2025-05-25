package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Doctor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SimpleDoctorDTO {
    private Long doctorId;
    private String firstName;
    private String lastName;
    private String specialization;

    public SimpleDoctorDTO(Doctor doctor) {
        if (doctor != null) {
            this.doctorId = doctor.getDoctorId();
            this.firstName = doctor.getFirstName();
            this.lastName = doctor.getLastName();
            this.specialization = doctor.getSpecialization();
        }
    }
}
