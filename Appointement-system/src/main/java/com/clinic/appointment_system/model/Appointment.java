// Path: Appointement-system/src/main/java/com/clinic/appointment_system/model/Appointment.java
package com.clinic.appointment_system.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.FutureOrPresent; // Use FutureOrPresent
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
// Removed: import java.time.format.DateTimeFormatter;
import java.util.List;

@Entity
@Data
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long appointmentId;

    @ManyToOne(fetch = FetchType.LAZY) // Use Lazy loading
    @JoinColumn(name = "patient_id", nullable = false) // patient is required
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY) // Use Lazy loading
    @JoinColumn(name = "doctor_id", nullable = false) // doctor is required
    private Doctor doctor;

    // Store the exact start time of the appointment (hourly slot start)
    @NotNull(message = "Appointment date and time are required")
    @FutureOrPresent(message = "Appointment date must be in the present or future") // Allow booking for today
    @Column(nullable = false)
    private LocalDateTime appointmentDate;

    @NotEmpty(message = "Reason for appointment is required")
    private String reason;

    @Column(length = 50) // Add length limit for status
    private String status; // e.g., Pending, Confirmed, Done, Cancelled

    // Timestamps for tracking
    @Column(nullable = false, updatable = false) // Ensure createdAt is not updated
    private LocalDateTime createdAt;

    private LocalDateTime confirmedAt;
    private LocalDateTime completedAt;
    private LocalDateTime cancelledAt; // Added cancelled timestamp
    
    @Lob // For potentially long text, suitable for findings
    @Column(columnDefinition = "TEXT") // Explicitly define as TEXT for cross-database compatibility
    private String doctorFindings; // New field for doctor's findings
    
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "appointment_recommended_services",
        joinColumns = @JoinColumn(name = "appointment_id"),
        inverseJoinColumns = @JoinColumn(name = "service_id")
    )
    private List<Service> recommendedServices = new ArrayList<>();
    @Lob
    @Column(columnDefinition = "TEXT")
    private String doctorReferralNotes; // Specific notes from doctor about the referral itself


    private boolean requiresServiceBookingFollowUp = false; // True if staff/admin needs to follow up

    private LocalDateTime serviceRecommendationTimestamp; // When the recommendation was made by the doctor

    @Column(length = 50)
    private String internalReferralStatus; // e.g., "Pending Staff Action", "Patient Contacted", "Services Booked", "Patient Declined"


    @PrePersist // Automatically set createdAt before persisting
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    

    // Lombok @Data provides getters and setters

    // Removed: setAppointmentDate(String) and parseAppointmentDate() methods
    // Removed: setAvailability(DoctorAvailability) method and the @ManyToOne link if decided obsolete.
    // Keep the link for now if historical data relies on it, but don't use it for new bookings.
    // @ManyToOne
    // @JoinColumn(name = "availability_id") // Make nullable if removing mandatory link
    // private DoctorAvailability availability;

    // Getters and Setters for Timestamps (provided by @Data)
    // public LocalDateTime getCreatedAt() { ... }
    // public void setCreatedAt(LocalDateTime createdAt) { ... }
    // public LocalDateTime getConfirmedAt() { ... }
    // public void setConfirmedAt(LocalDateTime confirmedAt) { ... }
    // public LocalDateTime getCompletedAt() { ... }
    // public void setCompletedAt(LocalDateTime completedAt) { ... }
     public LocalDateTime getCancelledAt() { return cancelledAt; }
     public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }


    // Other getters/setters (provided by @Data)
    // public Long getAppointmentId() { ... }
	// public void setAppointmentId(Long appointmentId) { ... }
	// public Patient getPatient() { ... }
	// public void setPatient(Patient patient) { ... }
	// public Doctor getDoctor() { ... }
	// public void setDoctor(Doctor doctor) { ... }
	// public LocalDateTime getAppointmentDate() { ... }
    // public void setAppointmentDate(LocalDateTime appointmentDate) { ... }
	// public String getReason() { ... }
	// public void setReason(String reason) { ... }
	// public String getStatus() { ... }
	// public void setStatus(String status) { ... }
}