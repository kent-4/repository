package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Referral;
import com.clinic.appointment_system.model.ReferralStatus;
import com.clinic.appointment_system.model.ReferralType;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class AdminDoctorReferralDTO {
    private Long referralId;
    private Long originatingAppointmentId;
    private String patientName;
    private String patientEmail;
    private String referringDoctorName;
    private LocalDateTime referralDate;
    private ReferralType referralType;
    private String referredToDoctorName; // Internal or External
    private String referredToClinicName; // External
    private String reasonForReferral;
    private ReferralStatus status;
    private String adminNotes;
    private boolean letterSent; // For external referrals

    public AdminDoctorReferralDTO(Referral referral) {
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
        this.referralType = referral.getReferralType();

        if (referral.getReferralType() == ReferralType.INTERNAL_TO_DOCTOR && referral.getReferredToInternalDoctor() != null) {
            this.referredToDoctorName = "Dr. " + referral.getReferredToInternalDoctor().getFirstName() + " " + referral.getReferredToInternalDoctor().getLastName() + " (Internal)";
        } else if (referral.getReferralType() == ReferralType.EXTERNAL) {
            this.referredToDoctorName = referral.getExternalDoctorName() != null ? referral.getExternalDoctorName() : "N/A";
            if (referral.getExternalDoctorSpecialization() != null && !referral.getExternalDoctorSpecialization().isEmpty()){
                 this.referredToDoctorName += " (" + referral.getExternalDoctorSpecialization() + ")";
            }
            this.referredToClinicName = referral.getExternalClinicName() != null ? referral.getExternalClinicName() : "N/A";
        } else {
            this.referredToDoctorName = "N/A";
        }

        this.reasonForReferral = referral.getReasonForReferral();
        this.adminNotes = referral.getAdminNotes();
        this.status = referral.getStatus();
        this.letterSent = referral.isReferralLetterSentViaEmail();
    }
}