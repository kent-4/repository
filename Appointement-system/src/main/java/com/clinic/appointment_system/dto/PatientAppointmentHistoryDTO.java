// Path: Appointement-system/src/main/java/com/clinic/appointment_system/dto/PatientAppointmentHistoryDTO.java
package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Appointment;

import java.time.LocalDateTime;

public class PatientAppointmentHistoryDTO {
    private Long appointmentId;
    private LocalDateTime appointmentDate;
    private String reason;
    private String status;
    private String doctorName; // Doctor who handled THIS appointment
    private String doctorFindings;

    public PatientAppointmentHistoryDTO(Appointment appointment) {
        this.appointmentId = appointment.getAppointmentId();
        this.appointmentDate = appointment.getAppointmentDate();
        this.reason = appointment.getReason();
        this.status = appointment.getStatus();
        if (appointment.getDoctor() != null) {
            this.doctorName = "Dr. " + appointment.getDoctor().getLastName();
        } else {
            this.doctorName = "N/A";
        }
        this.doctorFindings = appointment.getDoctorFindings();
    }

    // Getters (and setters if needed, though constructor is often sufficient for DTOs)
    public Long getAppointmentId() { return appointmentId; }
    public LocalDateTime getAppointmentDate() { return appointmentDate; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public String getDoctorName() { return doctorName; }
    public String getDoctorFindings() { return doctorFindings; }
}