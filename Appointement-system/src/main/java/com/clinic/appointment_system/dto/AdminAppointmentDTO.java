package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Appointment;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class AdminAppointmentDTO {

    private Long appointmentId;
    private String patientName; // Combined
    private String doctorName;  // Combined
    private LocalDateTime appointmentDate;
    private String status;
    private LocalDateTime createdAt;
    // Optional: Add if needed later by frontend, e.g., for details view
    // private String reason;
    // private LocalDateTime confirmedAt;
    // private LocalDateTime completedAt;
    // private LocalDateTime cancelledAt;


    // Mapping constructor remains the same
    public AdminAppointmentDTO(Appointment appointment) {
        this.appointmentId = appointment.getAppointmentId();
        this.patientName = (appointment.getPatient() != null)
                ? appointment.getPatient().getFirstName() + " " + appointment.getPatient().getLastName()
                : "N/A";
        this.doctorName = (appointment.getDoctor() != null)
                ? "Dr. " + appointment.getDoctor().getLastName() // Example format
                : "N/A";
        this.appointmentDate = appointment.getAppointmentDate();
        this.status = appointment.getStatus();
        this.createdAt = appointment.getCreatedAt();
    }
}