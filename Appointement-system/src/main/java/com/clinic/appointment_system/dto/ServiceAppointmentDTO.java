package com.clinic.appointment_system.dto;

import java.time.LocalDateTime;

public class ServiceAppointmentDTO {
    private Long id;
    private String patientFirstName;
    private String patientLastName;
    private String patientEmail;
    private String serviceName;
    private Long serviceId;
    private LocalDateTime appointmentDate;
    private String status;
    
    // Constructors
    public ServiceAppointmentDTO() {}
    
    public ServiceAppointmentDTO(Long id, String patientFirstName, String patientLastName,String patientEmail, 
                               String serviceName, Long serviceId, 
                               LocalDateTime appointmentDate, String status) {
        this.id = id;
        this.patientFirstName = patientFirstName;
        this.patientLastName = patientLastName;
        this.patientEmail = patientEmail;
        this.serviceName = serviceName;
        this.serviceId = serviceId;
        this.appointmentDate = appointmentDate;
        this.status = status;
    }
    
    public String getPatientFirstName() {
		return patientFirstName;
	}

	public void setPatientFirstName(String patientFirstName) {
		this.patientFirstName = patientFirstName;
	}

	public String getPatientLastName() {
		return patientLastName;
	}

	public void setPatientLastName(String patientLastName) {
		this.patientLastName = patientLastName;
	}

	// Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    
    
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