package com.clinic.appointment_system.dto;

import java.time.LocalDateTime;
// Lombok can be added here if desired: import lombok.*;

// @Data
// @NoArgsConstructor
// @AllArgsConstructor // If using constructor below
public class ServiceAppointmentDTO {
    private Long id;
    private String patientFirstName;
    private String patientLastName;
    private String patientEmail; // Currently in DTO, but not shown in the admin table (could be removed or kept)
    private String serviceName; // Assuming this holds the relevant service name(s)
    private Long serviceId; // Currently in DTO, potentially useful for filtering but not shown directly
    private LocalDateTime appointmentDate;
    private String status;

    // Keep or remove default constructor based on whether you add Lombok/other constructors
    public ServiceAppointmentDTO() {}

    // Constructor used by the repository query
     public ServiceAppointmentDTO(Long id, String patientFirstName, String patientLastName,String patientEmail,
                                String serviceName, Long serviceId,
                                LocalDateTime appointmentDate, String status) {
         this.id = id;
         this.patientFirstName = patientFirstName;
         this.patientLastName = patientLastName;
         this.patientEmail = patientEmail; // Keep if useful, otherwise remove
         this.serviceName = serviceName; // Ensure this correctly represents the service(s)
         this.serviceId = serviceId; // Keep if useful
         this.appointmentDate = appointmentDate;
         this.status = status;
     }

     // --- Getters and Setters ---
     // (Manually written currently, can be replaced by Lombok @Data)

     // Combine first/last name for easier use in table? Optional.
     public String getPatientFullName() {
        return (this.patientFirstName != null ? this.patientFirstName : "")
             + " " + (this.patientLastName != null ? this.patientLastName : "");
     }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPatientFirstName() { return patientFirstName; }
    public void setPatientFirstName(String patientFirstName) { this.patientFirstName = patientFirstName; }
    public String getPatientLastName() { return patientLastName; }
    public void setPatientLastName(String patientLastName) { this.patientLastName = patientLastName; }
    public String getPatientEmail() { return patientEmail; }
    public void setPatientEmail(String patientEmail) { this.patientEmail = patientEmail; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
    public LocalDateTime getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDateTime appointmentDate) { this.appointmentDate = appointmentDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}