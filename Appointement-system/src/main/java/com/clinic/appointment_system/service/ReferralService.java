package com.clinic.appointment_system.service;

import com.clinic.appointment_system.dto.AdminDoctorReferralDTO;
import com.clinic.appointment_system.model.*;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.DoctorRepository;
import com.clinic.appointment_system.repository.PatientRepository;
import com.clinic.appointment_system.repository.ReferralRepository;
import com.clinic.appointment_system.repository.ServiceRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReferralService {

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private ServiceRepository serviceRepository;

    @Transactional
    public Referral createReferral(Long originatingAppointmentId, Long patientId, Long referringDoctorId,
                                   ReferralType referralType, Long referredToInternalDoctorId,
                                   List<Long> referredToServiceIds, String externalDoctorName,
                                   String externalDoctorSpecialization, String externalClinicName,
                                   String externalClinicAddress, String externalClinicContact,
                                   String reasonForReferral, String clinicalSummaryForReferral) {

        Appointment originatingAppointment = appointmentRepository.findById(originatingAppointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Originating appointment not found with ID: " + originatingAppointmentId));

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found with ID: " + patientId));

        Doctor referringDoctor = doctorRepository.findById(referringDoctorId)
                .orElseThrow(() -> new EntityNotFoundException("Referring doctor not found with ID: " + referringDoctorId));

        Referral referral = new Referral();
        referral.setOriginatingAppointment(originatingAppointment);
        referral.setPatient(patient);
        referral.setReferringDoctor(referringDoctor);
        // referralDate and lastUpdated set by @PrePersist
        referral.setReferralType(referralType);
        referral.setReasonForReferral(reasonForReferral);
        referral.setClinicalSummaryForReferral(clinicalSummaryForReferral);
        referral.setStatus(ReferralStatus.PENDING_PATIENT_BOOKING);

        switch (referralType) {
            case INTERNAL_TO_DOCTOR:
                if (referredToInternalDoctorId == null) {
                    throw new IllegalArgumentException("Referred-to internal doctor ID is required for INTERNAL_TO_DOCTOR referral type.");
                }
                Doctor internalReferredDoctor = doctorRepository.findById(referredToInternalDoctorId)
                        .orElseThrow(() -> new EntityNotFoundException("Referred-to internal doctor not found with ID: " + referredToInternalDoctorId));
                referral.setReferredToInternalDoctor(internalReferredDoctor);
                break;
            case INTERNAL_TO_SERVICE:
                if (referredToServiceIds == null || referredToServiceIds.isEmpty()) {
                    throw new IllegalArgumentException("At least one service ID is required for INTERNAL_TO_SERVICE referral type.");
                }
                List<com.clinic.appointment_system.model.Service> services = serviceRepository.findAllById(referredToServiceIds);
                if (services.size() != referredToServiceIds.size()) {
                    // Find which IDs were not found for a better error message
                    List<Long> foundServiceIds = services.stream().map(com.clinic.appointment_system.model.Service::getId).collect(Collectors.toList());
                    List<Long> notFoundServiceIds = referredToServiceIds.stream().filter(id -> !foundServiceIds.contains(id)).collect(Collectors.toList());
                    throw new EntityNotFoundException("One or more referred-to services not found. Missing IDs: " + notFoundServiceIds);
                }
                referral.setReferredToServices(services);
                break;
            case EXTERNAL:
                referral.setExternalDoctorName(externalDoctorName);
                referral.setExternalDoctorSpecialization(externalDoctorSpecialization);
                referral.setExternalClinicName(externalClinicName);
                referral.setExternalClinicAddress(externalClinicAddress);
                referral.setExternalClinicContact(externalClinicContact);
                break;
            default:
                throw new IllegalArgumentException("Invalid referral type specified.");
        }

        return referralRepository.save(referral);
    }

    public Referral getReferralById(Long referralId) {
        return referralRepository.findById(referralId)
                .orElseThrow(() -> new EntityNotFoundException("Referral not found with ID: " + referralId));
    }

    public List<Referral> getPendingInternalDoctorReferralsForPatient(Long patientId) {
        return referralRepository.findByPatientPatientIdAndStatusAndReferralType(
                patientId, ReferralStatus.PENDING_PATIENT_BOOKING, ReferralType.INTERNAL_TO_DOCTOR);
    }
    
    public List<Referral> getPendingInternalDoctorReferralsForPatientToDoctor(Long patientId, Long targetDoctorId) {
        return referralRepository.findByPatientPatientIdAndStatusAndReferralTypeAndReferredToInternalDoctorDoctorId(
                patientId, ReferralStatus.PENDING_PATIENT_BOOKING, ReferralType.INTERNAL_TO_DOCTOR, targetDoctorId);
    }

    public List<Referral> getPendingInternalServiceReferralsForPatient(Long patientId) {
        return referralRepository.findByPatientPatientIdAndStatusAndReferralType(
                patientId, ReferralStatus.PENDING_PATIENT_BOOKING, ReferralType.INTERNAL_TO_SERVICE);
    }
    
    public List<Referral> getPendingInternalServiceReferralsForPatientForServices(Long patientId, List<Long> targetServiceIds) {
        if (targetServiceIds == null || targetServiceIds.isEmpty()) {
            return Collections.emptyList();
        }
        return referralRepository.findByPatientForServicesAndStatus(
                patientId, ReferralStatus.PENDING_PATIENT_BOOKING, ReferralType.INTERNAL_TO_SERVICE, targetServiceIds);
    }


    @Transactional
    public Referral linkBookingToReferral(Long referralId, Appointment consultationAppointment, ServiceAppointment serviceAppointment) {
        Referral referral = getReferralById(referralId); // Uses the enhanced getReferralById

        if (referral.getStatus() != ReferralStatus.PENDING_PATIENT_BOOKING) {
            // Log a warning or decide if re-linking is allowed. For now, strict.
            System.err.println("Attempt to link booking to a referral (ID: " + referralId + ") not in PENDING_PATIENT_BOOKING status. Current status: " + referral.getStatus());
            return referral; // Or throw new IllegalStateException("Referral is not pending patient booking.");
        }

        boolean linked = false;
        if (consultationAppointment != null && referral.getReferralType() == ReferralType.INTERNAL_TO_DOCTOR) {
            // Optional: Stricter check if booked doctor matches referred doctor
            if (referral.getReferredToInternalDoctor() != null &&
                !referral.getReferredToInternalDoctor().getDoctorId().equals(consultationAppointment.getDoctor().getDoctorId())) {
            	System.err.println("Error linking referral: Booked doctor (ID: " + consultationAppointment.getDoctor().getDoctorId() +
                        ") does not match the referred doctor (ID: " + referral.getReferredToInternalDoctor().getDoctorId() +
                        ") for referral ID " + referralId + ".");
     // Option A: Throw an exception that the controller can catch
     throw new IllegalStateException("The booked doctor does not match the doctor specified in the referral. The referral cannot be linked to this appointment.");
     // Option B: Simply don't link and don't change status (less explicit to the user unless controller handles it)
     // linked = false; // Ensure 'linked' remains false or isn't set to true
     // --- END MODIFICATION ---
            }
            referral.setBookedConsultationAppointment(consultationAppointment);
            linked = true;
        } else if (serviceAppointment != null && referral.getReferralType() == ReferralType.INTERNAL_TO_SERVICE) {
            // Optional: Stricter check if booked services match referred services
            // This is complex because it's a list. For simplicity, we assume if they book *any* service
            // after a service referral, and the frontend passes this referral ID, it's fulfilling it.
            referral.setBookedServiceAppointment(serviceAppointment);
            linked = true;
        } else if (consultationAppointment == null && serviceAppointment == null) {
             throw new IllegalArgumentException("At least one type of booked appointment (consultation or service) must be provided to link to referral ID: " + referralId);
        } else {
            // This case means the booked appointment type doesn't match the referral type.
            // Example: Referral was for a Doctor, but a ServiceAppointment was passed.
            System.err.println("Warning: Mismatch between referral type (" + referral.getReferralType() + 
                               ") and provided booked appointment type for referral ID: " + referralId + ". Not linking.");
            // Not throwing an error, just logging and not linking. Or you could throw.
            return referral; 
        }
        
        if (linked) {
            referral.setStatus(ReferralStatus.BOOKING_COMPLETED);
        }
        return referralRepository.save(referral);
    }
    
    @Transactional
    public Referral markReferralLetterSent(Long referralId) {
        Referral referral = getReferralById(referralId);
        if (referral.getReferralType() != ReferralType.EXTERNAL) {
            throw new IllegalArgumentException("Referral letters can only be marked as sent for EXTERNAL referrals. ID: " + referralId);
        }
        referral.setReferralLetterSentViaEmail(true);
        // Consider if status should change, e.g., EXTERNAL_LETTER_SENT or keep it based on booking if any
        // For now, let's assume this is an independent action.
        return referralRepository.save(referral);
    }
    
    public List<AdminDoctorReferralDTO> getAllDoctorReferralsForAdmin() {
        List<ReferralType> doctorReferralTypes = Arrays.asList(ReferralType.INTERNAL_TO_DOCTOR, ReferralType.EXTERNAL);
        // Assuming you want to see all statuses, or you can filter by specific statuses
        List<Referral> referrals = referralRepository.findAll().stream()
                .filter(r -> doctorReferralTypes.contains(r.getReferralType()))
                .sorted(Comparator.comparing(Referral::getReferralDate).reversed()) // Example sort
                .collect(Collectors.toList());
        return referrals.stream().map(AdminDoctorReferralDTO::new).collect(Collectors.toList());
    }

    @Transactional
    public Referral updateReferralStatusByAdmin(Long referralId, ReferralStatus newStatus, String adminNotes) {
        Referral referral = getReferralById(referralId); // Uses existing method
        // Add any specific logic for admin updates if needed, e.g. logging who made the change
        referral.setStatus(newStatus);
        // Potentially add an admin notes field to Referral entity if you want to track 'adminNotes'
        // referral.setAdminNotes(adminNotes); 
        referralRepository.save(referral);
        
        // TODO: Optionally send notifications based on status change
        // For example, if admin marks as "PATIENT_CONTACTED_FOR_EXTERNAL_REFERRAL"
        // or "EXTERNAL_BOOKING_ASSISTANCE_PROVIDED"

        return referral;
    }
}