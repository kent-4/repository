// File: Appointement-system/src/main/java/com/clinic/appointment_system/dto/ServiceAppointmentHistoryDTO.java
package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.ServiceAppointment; // Assuming ServiceResult is part of ServiceAppointment
import java.time.LocalDateTime;
import java.util.stream.Collectors;

public class ServiceAppointmentHistoryDTO {
    private Long serviceAppointmentId;
    private LocalDateTime appointmentDate;
    private String serviceNames;
    private String status;
    private String staffName;
    private boolean hasDetailedResults; // Changed from hasResults
    private String resultSummarySnippet; // New field for a brief summary

    public ServiceAppointmentHistoryDTO(ServiceAppointment sa) {
        this.serviceAppointmentId = sa.getId();
        this.appointmentDate = sa.getAppointmentDate();
        if (sa.getServices() != null && !sa.getServices().isEmpty()) {
            this.serviceNames = sa.getServices().stream()
                                  .map(com.clinic.appointment_system.model.Service::getName)
                                  .collect(Collectors.joining(", "));
        } else {
            this.serviceNames = "N/A";
        }
        this.status = sa.getStatus();
        if (sa.getAssignedStaff() != null) {
            this.staffName = sa.getAssignedStaff().getFirstName() + " " + sa.getAssignedStaff().getLastName();
        } else {
            this.staffName = "Not Assigned";
        }

        // Check for detailed results in the ServiceResult entity
        if (sa.getResult() != null) {
            this.hasDetailedResults = true;
            if (sa.getResult().getOverallSummaryOrInterpretation() != null && 
                !sa.getResult().getOverallSummaryOrInterpretation().trim().isEmpty()) {
                String summary = sa.getResult().getOverallSummaryOrInterpretation().trim();
                this.resultSummarySnippet = summary.length() > 70 ? summary.substring(0, 67) + "..." : summary;
            } else if (sa.getResult().getParameters() != null && !sa.getResult().getParameters().isEmpty()){
                 this.resultSummarySnippet = sa.getResult().getParameters().size() + " parameter(s) recorded.";
            } else {
                this.resultSummarySnippet = "Results entered (no summary).";
            }
        } else {
            this.hasDetailedResults = false;
            this.resultSummarySnippet = "No results entered yet.";
        }
    }

    // Getters
    public Long getServiceAppointmentId() { return serviceAppointmentId; }
    public LocalDateTime getAppointmentDate() { return appointmentDate; }
    public String getServiceNames() { return serviceNames; }
    public String getStatus() { return status; }
    public String getStaffName() { return staffName; }
    public boolean isHasDetailedResults() { return hasDetailedResults; } // Getter for boolean
    public String getResultSummarySnippet() { return resultSummarySnippet; }
}