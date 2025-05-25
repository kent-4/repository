package com.clinic.appointment_system.model;

public enum ReferralType {
    INTERNAL_TO_DOCTOR, // Referral to another doctor within the same clinic
    INTERNAL_TO_SERVICE, // Referral to a service within the same clinic
    EXTERNAL // Referral to an external doctor or facility
}