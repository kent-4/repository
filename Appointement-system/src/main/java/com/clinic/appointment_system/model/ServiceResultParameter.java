
package com.clinic.appointment_system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;


@Data
@Entity
@NoArgsConstructor
@Table(name = "service_result_parameters") // Explicit table name
public class ServiceResultParameter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_result_id", nullable = false)
    @ToString.Exclude // Avoid circular dependency issues with Lombok's toString
    private ServiceResult serviceResult;

    @Column(nullable = false, length = 255)
    private String parameterName;       // e.g., "Hemoglobin", "Heart Rate", "Finding Description", "THC"

    @Column(length = 2000, nullable = true) // Increased length for textual values or short narratives
    private String valueString;         // For textual results, selections, or string representation of numeric/coded

    @Column(nullable = true)
    private Double valueNumeric;        // For quantitative results

    @Column(nullable = true)
    private Boolean valueBoolean;       // For true/false or detected/not-detected if not using flag

    @Column(length = 50, nullable = true)
    private String unit;                // e.g., "g/dL", "bpm", "ms", "ng/mL"

    @Column(length = 255, nullable = true)
    private String referenceRange;      // e.g., "60-100", "12.0-15.5 g/dL"

    @Enumerated(EnumType.STRING)
    @Column(length = 50, nullable = true)
    private ResultInterpretationFlag interpretationFlag;

    @Column(nullable = true)
    private Integer displayOrder;       // For ordering parameters in reports

    // Constructors for convenience
    public ServiceResultParameter(String parameterName, String valueString, String unit, String referenceRange, ResultInterpretationFlag flag) {
        this.parameterName = parameterName;
        this.valueString = valueString;
        this.unit = unit;
        this.referenceRange = referenceRange;
        this.interpretationFlag = flag;
    }

    public ServiceResultParameter(String parameterName, Double valueNumeric, String unit, String referenceRange, ResultInterpretationFlag flag) {
        this.parameterName = parameterName;
        this.valueNumeric = valueNumeric;
        this.unit = unit;
        this.referenceRange = referenceRange;
        this.interpretationFlag = flag;
    }
     public ServiceResultParameter(String parameterName, Boolean valueBoolean, ResultInterpretationFlag flag) {
        this.parameterName = parameterName;
        this.valueBoolean = valueBoolean;
        this.interpretationFlag = flag;
    }
}