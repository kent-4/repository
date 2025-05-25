package com.clinic.appointment_system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@Table(name = "referrals")
public class Referral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long referralId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "originating_appointment_id", nullable = false)
    private Appointment originatingAppointment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "referring_doctor_id", nullable = false)
    private Doctor referringDoctor;

    @Column(nullable = false)
    private LocalDateTime referralDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ReferralType referralType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "referred_to_internal_doctor_id")
    private Doctor referredToInternalDoctor;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "referral_services",
            joinColumns = @JoinColumn(name = "referral_id"),
            inverseJoinColumns = @JoinColumn(name = "service_id")
    )
    private List<Service> referredToServices;

    private String externalDoctorName;
    private String externalDoctorSpecialization;
    private String externalClinicName;
    private String externalClinicAddress;
    private String externalClinicContact;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String reasonForReferral;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String clinicalSummaryForReferral;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ReferralStatus status;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booked_consultation_appointment_id") // Renamed for clarity
    private Appointment bookedConsultationAppointment;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booked_service_appointment_id") // New field for service appointments
    private ServiceAppointment bookedServiceAppointment;
    
    @Lob // For potentially longer text
    @Column(columnDefinition = "TEXT", name = "admin_notes") // Specify column name if desired
    private String adminNotes;
    
    private boolean referralLetterSentViaEmail = false;
    private LocalDateTime lastUpdated;

    @PrePersist
    protected void onCreate() {
        referralDate = LocalDateTime.now();
        lastUpdated = LocalDateTime.now();
        if (status == null) {
            status = ReferralStatus.PENDING_PATIENT_BOOKING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}