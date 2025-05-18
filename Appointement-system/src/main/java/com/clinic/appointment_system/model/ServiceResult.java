// File: Appointement-system/src/main/java/com/clinic/appointment_system/model/ServiceResult.java
package com.clinic.appointment_system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@Table(name = "service_results") // Explicit table name
public class ServiceResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_appointment_id", nullable = false, unique = true)
    @ToString.Exclude
    private ServiceAppointment serviceAppointment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entered_by_staff_id", nullable = false)
    @ToString.Exclude
    private User enteredByStaff;

    @Column(nullable = false)
    private LocalDateTime resultEntryTimestamp;

    @Column(nullable = true) // Nullable as per your decision for ECG/Ultrasound
    private LocalDateTime specimenCollectionTimestamp;

    @Lob // For longer text
    @Column(columnDefinition = "TEXT", nullable = true)
    private String overallSummaryOrInterpretation;

    @OneToMany(mappedBy = "serviceResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ServiceResultParameter> parameters = new ArrayList<>();

    @Column(length = 100, nullable = true)
    private String testPanelType; // Specific for Drug Test, e.g., "5-panel"

    @Column(length = 255, nullable = true)
    private String examType;      // Specific for Ultrasound, e.g., "Abdominal Full"
    
    // Optional fields for external file references
    @Column(length = 512, nullable = true)
    private String externalReportUrl; 

    @Column(length = 255, nullable = true)
    private String attachmentDescription;


    @PrePersist
    protected void onCreate() {
        resultEntryTimestamp = LocalDateTime.now();
    }

    // Helper method to add parameters and maintain the bidirectional relationship
    public void addParameter(ServiceResultParameter parameter) {
        if (parameter != null) {
            if (this.parameters == null) {
                this.parameters = new ArrayList<>();
            }
            this.parameters.add(parameter);
            parameter.setServiceResult(this);
        }
    }

    public void removeParameter(ServiceResultParameter parameter) {
        if (parameter != null && this.parameters != null) {
            this.parameters.remove(parameter);
            parameter.setServiceResult(null);
        }
    }
}