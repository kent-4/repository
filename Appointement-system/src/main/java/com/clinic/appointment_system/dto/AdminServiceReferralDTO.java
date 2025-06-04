package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Referral;
import com.clinic.appointment_system.model.ReferralStatus;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class AdminServiceReferralDTO {
    private Long referralId;
    private Long originatingAppointmentId;
    private String patientName;
    private String patientEmail;
    private String referringDoctorName;
    private LocalDateTime referralDate;
    private List<String> referredServices;
    private List<Long> referredServiceIds;
    private String reasonForReferral;
    private ReferralStatus status;
    private String adminNotes;

    public AdminServiceReferralDTO(Referral referral) {
        this.referralId = referral.getReferralId();
        if (referral.getOriginatingAppointment() != null) {
            this.originatingAppointmentId = referral.getOriginatingAppointment().getAppointmentId();
        }
        if (referral.getPatient() != null) {
            this.patientName = referral.getPatient().getFirstName() + " " + referral.getPatient().getLastName();
            this.patientEmail = referral.getPatient().getEmail();
        }
        if (referral.getReferringDoctor() != null) {
            this.referringDoctorName = "Dr. " + referral.getReferringDoctor().getFirstName() + " " + referral.getReferringDoctor().getLastName();
        }
        this.referralDate = referral.getReferralDate();
        if (referral.getReferredToServices() != null && !referral.getReferredToServices().isEmpty()) {
            this.referredServices = referral.getReferredToServices().stream()
                .map(com.clinic.appointment_system.model.Service::getName)
                .collect(Collectors.toList());
            // ---- START NEW CODE ----
            this.referredServiceIds = referral.getReferredToServices().stream()
                .map(com.clinic.appointment_system.model.Service::getId)
                .collect(Collectors.toList());
            // ---- END NEW CODE ----
        } else {
            // Initialize lists if services are null or empty
            this.referredServices = new ArrayList<>();
            this.referredServiceIds = new ArrayList<>();
        }
        this.reasonForReferral = referral.getReasonForReferral();
        this.status = referral.getStatus();
        this.adminNotes = referral.getAdminNotes();
    }
}