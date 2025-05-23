// Path: Appointement-system/src/main/java/com/clinic/appointment_system/dto/AdminAppointmentDTO.java
package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Service;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class AdminAppointmentDTO {

    private Long appointmentId;
    private String patientName; // Combined
    private String patientEmailForBooking; // For linking to booking page
    private String doctorName;  // Combined
    private LocalDateTime appointmentDate;
    private String status;
    private LocalDateTime createdAt;

    // New fields for referral display
    private String recommendedServicesNotes;
    private String internalReferralStatus;
    private LocalDateTime serviceRecommendationTimestamp;
    private String recommendedServicesDisplay; // To show comma-separated service names
    private List<Long> recommendedServiceIdsForBooking; // For passing to direct booking
    private String doctorReferralNotesDisplay; // To show doctor's referral notes


    public AdminAppointmentDTO(Appointment appointment) {
        this.appointmentId = appointment.getAppointmentId();
        if (appointment.getPatient() != null) {
            this.patientName = appointment.getPatient().getFirstName() + " " + appointment.getPatient().getLastName();
            this.patientEmailForBooking = appointment.getPatient().getEmail();
        } else {
            this.patientName = "N/A";
            this.patientEmailForBooking = "";
        }
        this.doctorName = (appointment.getDoctor() != null)
                ? "Dr. " + appointment.getDoctor().getLastName() // Example format
                : "N/A";
        this.appointmentDate = appointment.getAppointmentDate();
        this.status = appointment.getStatus();
        this.createdAt = appointment.getCreatedAt();

        // Populate new fields
        this.recommendedServicesNotes = appointment.getDoctorReferralNotes();
        this.internalReferralStatus = appointment.getInternalReferralStatus();
        this.serviceRecommendationTimestamp = appointment.getServiceRecommendationTimestamp();
        this.doctorReferralNotesDisplay = appointment.getDoctorReferralNotes();
        if (appointment.getRecommendedServices() != null && !appointment.getRecommendedServices().isEmpty()) {
            this.recommendedServicesDisplay = appointment.getRecommendedServices().stream()
                                                .map(Service::getName)
                                                .collect(Collectors.joining(", "));
            this.recommendedServiceIdsForBooking = appointment.getRecommendedServices().stream()
                                                     .map(Service::getId)
                                                     .collect(Collectors.toList());
        } else {
            this.recommendedServicesDisplay = "None";
            this.recommendedServiceIdsForBooking = new ArrayList<>();
        }
    
    }
}