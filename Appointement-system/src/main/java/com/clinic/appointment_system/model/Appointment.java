package com.clinic.appointment_system.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Entity
@Data
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long appointmentId;

    @ManyToOne
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "doctor_id")
    private Doctor doctor;

    @NotNull(message = "Appointment date and time are required")
    @Future(message = "Appointment date must be in the future")
    private LocalDateTime appointmentDate;

    @NotEmpty(message = "Reason for appointment is required")
    private String reason;

    private String status;
    
 // Add timestamp fields
    private LocalDateTime createdAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime completedAt;
    
    // Initialize createdAt in constructor
    public Appointment() {
        this.createdAt = LocalDateTime.now();
    }
    
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }
    
    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }
    
    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
    
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
    
    
	public Long getAppointmentId() {
		return appointmentId;
	}
	public void setAppointmentId(Long appointmentId) {
		this.appointmentId = appointmentId;
	}
	public Patient getPatient() {
		return patient;
	}
	public void setPatient(Patient patient) {
		this.patient = patient;
	}
	public Doctor getDoctor() {
		return doctor;
	}
	public void setDoctor(Doctor doctor) {
		this.doctor = doctor;
	}
	public LocalDateTime getAppointmentDate() {
		return appointmentDate;
	}
	
	public void setAppointmentDate(String appointmentDateString) {
        // Convert "Saturday 13:02 - 21:02" to LocalDateTime
        this.appointmentDate = parseAppointmentDate(appointmentDateString);
    }

	private LocalDateTime parseAppointmentDate(String appointmentDateString) {
	    if (appointmentDateString == null || appointmentDateString.isEmpty()) {
	        return null;
	    }

	    try {
	        // Example input: "Saturday 13:02 - 21:02"
	        String[] parts = appointmentDateString.split(" ");
	        String dayOfWeek = parts[0]; // "Saturday"
	        String startTime = parts[1]; // "13:02"

	        // Convert day to actual date
	        LocalDateTime now = LocalDateTime.now();
	        LocalDateTime appointmentDate = now.with(java.time.DayOfWeek.valueOf(dayOfWeek.toUpperCase()));

	        // If the selected day has already passed this week, move to next week
	        if (appointmentDate.isBefore(now)) {
	            appointmentDate = appointmentDate.plusWeeks(1);
	        }

	        // Parse time and apply it to the date
	        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
	        appointmentDate = appointmentDate.with(java.time.LocalTime.parse(startTime, timeFormatter));

	        return appointmentDate;
	    } catch (Exception e) {
	        throw new IllegalArgumentException("Invalid appointment date format: " + appointmentDateString, e);
	    }

    }
	public void setAppointmentDate(LocalDateTime appointmentDate) {
		this.appointmentDate = appointmentDate;
	}
	public String getReason() {
		return reason;
	}
	public void setReason(String reason) {
		this.reason = reason;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public void setAvailability(DoctorAvailability selectedAvailability) {
		// TODO Auto-generated method stub
		
	}
}