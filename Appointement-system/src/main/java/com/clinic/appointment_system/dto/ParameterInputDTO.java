// File: Appointement-system/src/main/java/com/clinic/appointment_system/dto/ParameterInputDTO.java
package com.clinic.appointment_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ParameterInputDTO {

    @NotBlank(message = "Parameter name is required.")
    @Size(max = 255, message = "Parameter name cannot exceed 255 characters.")
    private String parameterName;

    @Size(max = 2000, message = "String value cannot exceed 2000 characters.")
    private String valueString; // Used for text, selections, or general values

    private Double valueNumeric;    // Used for numbers

    private Boolean valueBoolean;   // Used for true/false type results

    @Size(max = 50, message = "Unit cannot exceed 50 characters.")
    private String unit;

    @Size(max = 255, message = "Reference range cannot exceed 255 characters.")
    private String referenceRange;

    @Size(max = 50, message = "Interpretation flag cannot exceed 50 characters.")
    private String interpretationFlag; // Will be converted to ResultInterpretationFlag enum in service

    private Integer displayOrder;
}