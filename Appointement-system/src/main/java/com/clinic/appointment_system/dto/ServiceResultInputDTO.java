// File: Appointement-system/src/main/java/com/clinic/appointment_system/dto/ServiceResultInputDTO.java
package com.clinic.appointment_system.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class ServiceResultInputDTO {

    // This might be submitted from a hidden field or a date picker in the results form
    private LocalDateTime specimenCollectionTimestamp;

    @Size(max = 5000, message = "Overall summary cannot exceed 5000 characters.") // Max length for TEXT
    private String overallSummaryOrInterpretation;

    @Size(max = 100, message = "Test panel type cannot exceed 100 characters.")
    private String testPanelType; // For Drug Test

    @Size(max = 255, message = "Exam type cannot exceed 255 characters.")
    private String examType;      // For Ultrasound

    @Valid // Enable validation for nested objects in the list
    @NotEmpty(message = "At least one result parameter must be provided if specific parameters are applicable for this service.")
    private List<@Valid ParameterInputDTO> parameters = new ArrayList<>();
    
    // Optional fields for external file references, if staff can input these
    @Size(max = 512)
    private String externalReportUrl;

    @Size(max = 255)
    private String attachmentDescription;
}