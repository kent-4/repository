package com.clinic.appointment_system.model;

public enum ResultInterpretationFlag {
    NORMAL,             // Within expected reference range or typical findings
    ABNORMAL,           // General abnormal flag
    LOW,                // Below reference range (for numeric values)
    HIGH,               // Above reference range (for numeric values)
    CRITICAL_LOW,       // Critically low, may require immediate attention
    CRITICAL_HIGH,      // Critically high, may require immediate attention
    BORDERLINE,         // Near the edge of reference ranges
    POSITIVE,           // Test result is positive
    NEGATIVE,           // Test result is negative
    INCONCLUSIVE,       // Result could not be determined or is ambiguous
    REACTIVE,           // Often used in serology/immunology
    NON_REACTIVE,       // Often used in serology/immunology
    DETECTED,           // Substance or finding was detected
    NOT_DETECTED,       // Substance or finding was not detected
    PROLONGED,          // e.g., for ECG intervals
    SHORTENED,          // e.g., for ECG intervals
    SIGNIFICANT,        // A finding that is clinically significant
    NON_SIGNIFICANT,    // A finding that is not clinically significant
    SATISFACTORY,       // e.g., for specimen quality or image quality
    UNSATISFACTORY,     // e.g., for specimen quality or image quality
    INDETERMINATE,      // Similar to inconclusive
    EQUIVOCAL,          // Ambiguous result
    REFER_TO_NOTES      // Indicates that details or interpretation is in the narrative notes
    // Add more as needed for your specific clinic's reporting requirements
}