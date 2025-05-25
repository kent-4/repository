package com.clinic.appointment_system.model;

public enum ReferralStatus {
    PENDING_PATIENT_BOOKING,      // Patient needs to book the referred appointment/service
    PATIENT_DECLINED,             // Patient declined the referral
    BOOKING_COMPLETED,            // The referred appointment/service has been booked by the patient
    APPOINTMENT_COMPLETED,        // The referred appointment/service itself is completed
    EXTERNAL_LETTER_GENERATED,    // For external referrals, letter has been generated
    EXTERNAL_LETTER_SENT,         // For external referrals, letter has been sent (e.g., via email)
    CANCELLED_BY_DOCTOR,          // Referral was cancelled by the referring doctor
    EXPIRED                       // Referral expired if not acted upon (optional)
}