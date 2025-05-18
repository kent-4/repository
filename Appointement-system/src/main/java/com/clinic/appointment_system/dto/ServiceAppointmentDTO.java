// File: Appointement-system/src/main/java/com/clinic/appointment_system/dto/ServiceAppointmentDTO.java
package com.clinic.appointment_system.dto;

import java.time.LocalDateTime;

import com.clinic.appointment_system.model.User;
// Remove import for Collectors if not used directly here

public class ServiceAppointmentDTO {
    private Long id;
    private String patientFirstName;
    private String patientLastName;
    private String patientEmail; // Keep for patient identification
    private String serviceName;  // Represents the concatenated names of services in the appointment
    private Long primaryServiceId; // ID of the first service, or a representative one
    private LocalDateTime appointmentDate;
    private String status;
    private Long assignedStaffUserId;
    private String assignedStaffName;
    private boolean hasDetailedResults; // New field to indicate if results are present via ServiceResult
    private String resultSummarySnippet;

    public ServiceAppointmentDTO() {}

    // Constructor for basic info from entity (used by mapToDTO)
    public ServiceAppointmentDTO(Long id, String patientFirstName, String patientLastName, String patientEmail,
                                 String serviceName, Long primaryServiceId,
                                 LocalDateTime appointmentDate, String status,
                                 User assignedStaff, // Pass the User object to get ID and Name
                                 boolean hasResults) {
        this.id = id;
        this.patientFirstName = patientFirstName;
        this.patientLastName = patientLastName;
        this.patientEmail = patientEmail;
        this.serviceName = serviceName;
        this.primaryServiceId = primaryServiceId;
        this.appointmentDate = appointmentDate;
        this.status = status;
        if (assignedStaff != null) {
            this.assignedStaffUserId = assignedStaff.getId();
            this.assignedStaffName = (assignedStaff.getFirstName() + " " + assignedStaff.getLastName()).trim();
        } else {
            this.assignedStaffUserId = null;
            this.assignedStaffName = "Not Assigned";
        }
        this.hasDetailedResults = hasResults;
    }


    public String getResultSummarySnippet() {
		return resultSummarySnippet;
	}

	public void setResultSummarySnippet(String resultSummarySnippet) {
		this.resultSummarySnippet = resultSummarySnippet;
	}

	public boolean isHasDetailedResults() {
		return hasDetailedResults;
	}

	public void setHasDetailedResults(boolean hasDetailedResults) {
		this.hasDetailedResults = hasDetailedResults;
	}

	// Getters and Setters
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
    public Long getPrimaryServiceId() { return primaryServiceId; } // Renamed for clarity
    public void setPrimaryServiceId(Long primaryServiceId) { this.primaryServiceId = primaryServiceId; }
    public LocalDateTime getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDateTime appointmentDate) { this.appointmentDate = appointmentDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getAssignedStaffUserId() { return assignedStaffUserId; }
    public void setAssignedStaffUserId(Long assignedStaffUserId) { this.assignedStaffUserId = assignedStaffUserId; }
    public String getAssignedStaffName() { return assignedStaffName; }
    public void setAssignedStaffName(String assignedStaffName) { this.assignedStaffName = assignedStaffName; }
    

    public String getPatientFullName() {
        return (this.patientFirstName != null ? this.patientFirstName.trim() : "")
             + " " + (this.patientLastName != null ? this.patientLastName.trim() : "");
    }
}