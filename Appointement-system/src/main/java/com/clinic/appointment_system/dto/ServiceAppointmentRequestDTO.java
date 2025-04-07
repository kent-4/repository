package com.clinic.appointment_system.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ServiceAppointmentRequestDTO {

    @NotNull(message = "Service ID is required")
    private Long serviceId;

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Please provide a valid phone number")
    private String phoneNumber;

    @NotNull(message = "Start time is required")
    @FutureOrPresent(message = "Start time must be in the present or future")
    private LocalDateTime startTimestamp;

    @NotNull(message = "End time is required")
    @FutureOrPresent(message = "End time must be in the present or future")
    private LocalDateTime endTimestamp;

    @NotBlank(message = "Reason for appointment is required")
    private String reason;

    // Constructor for easier object creation
    public ServiceAppointmentRequestDTO(Long serviceId, String firstName, String lastName, String email, String phoneNumber, LocalDateTime startTimestamp, LocalDateTime endTimestamp, String reason) {
        this.serviceId = serviceId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.startTimestamp = startTimestamp;
        this.endTimestamp = endTimestamp;
        this.reason = reason;
    }

    public ServiceAppointmentRequestDTO() {
        // Default constructor
    }

	public String getFirstName() {
		// TODO Auto-generated method stub
		return null;
	}

	public String getLastName() {
		// TODO Auto-generated method stub
		return null;
	}

	public String getEmail() {
		// TODO Auto-generated method stub
		return null;
	}

	public String getPhoneNumber() {
		// TODO Auto-generated method stub
		return null;
	}

	public LocalDateTime getStartTimestamp() {
		// TODO Auto-generated method stub
		return null;
	}
}