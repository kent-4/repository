package com.clinic.appointment_system.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data // Adds getters, setters, toString, equals, hashCode automatically
public class AppointmentRequestDTO {

    // Patient Details
    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name cannot exceed 50 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name cannot exceed 50 characters")
    private String lastName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9. ()-]{7,25}$", message = "Invalid phone number format") // Adjust pattern as needed
    private String phoneNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100, message = "Email cannot exceed 100 characters")
    private String email;

    // Appointment Details
    @NotNull(message = "Doctor selection is required")
    private Long doctorId;

    @NotNull(message = "Appointment time selection is required")
    private LocalDateTime startTimestamp; // Store the parsed LocalDateTime directly

    @NotBlank(message = "Reason for appointment is required")
    @Size(max = 500, message = "Reason cannot exceed 500 characters")
    private String reason;

    @AssertTrue(message = "You must agree to the Data Privacy Act") // For the checkbox
    private boolean privacyAgreement;

    // No-arg constructor needed for frameworks
    public AppointmentRequestDTO() {}

    // Optional: Add a constructor if needed, but @Data handles fields
}