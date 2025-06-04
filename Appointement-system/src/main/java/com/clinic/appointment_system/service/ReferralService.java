// Path: Appointement-system/src/main/java/com/clinic/appointment_system/service/ReferralService.java
package com.clinic.appointment_system.service;

import com.clinic.appointment_system.dto.AdminDoctorReferralDTO;
import com.clinic.appointment_system.dto.AdminServiceReferralDTO; // ++ Add this import ++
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
            System.err.println("Attempt to link booking to a referral (ID: " + referralId + ") not in PENDING_PATIENT_BOOKING status. Current status: " + referral.getStatus());
            return referral;
        }

        boolean linked = false;
        if (consultationAppointment != null && referral.getReferralType() == ReferralType.INTERNAL_TO_DOCTOR) {
            if (referral.getReferredToInternalDoctor() != null &&
                !referral.getReferredToInternalDoctor().getDoctorId().equals(consultationAppointment.getDoctor().getDoctorId())) {
            	System.err.println("Error linking referral: Booked doctor (ID: " + consultationAppointment.getDoctor().getDoctorId() +
                        ") does not match the referred doctor (ID: " + referral.getReferredToInternalDoctor().getDoctorId() +
                        ") for referral ID " + referralId + ".");
                 throw new IllegalStateException("The booked doctor does not match the doctor specified in the referral. The referral cannot be linked to this appointment.");
            }
            referral.setBookedConsultationAppointment(consultationAppointment);
            linked = true;
        } else if (serviceAppointment != null && referral.getReferralType() == ReferralType.INTERNAL_TO_SERVICE) {
            referral.setBookedServiceAppointment(serviceAppointment);
            linked = true;
        } else if (consultationAppointment == null && serviceAppointment == null) {
             throw new IllegalArgumentException("At least one type of booked appointment (consultation or service) must be provided to link to referral ID: " + referralId);
        } else {
            System.err.println("Warning: Mismatch between referral type (" + referral.getReferralType() + 
                               ") and provided booked appointment type for referral ID: " + referralId + ". Not linking.");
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
        return referralRepository.save(referral);
    }
    
    public List<AdminDoctorReferralDTO> getAllDoctorReferralsForAdmin() {
        List<ReferralType> doctorReferralTypes = Arrays.asList(ReferralType.INTERNAL_TO_DOCTOR, ReferralType.EXTERNAL);
        List<Referral> referrals = referralRepository.findAll().stream()
                .filter(r -> doctorReferralTypes.contains(r.getReferralType()))
                .sorted(Comparator.comparing(Referral::getReferralDate).reversed()) 
                .collect(Collectors.toList());
        return referrals.stream().map(AdminDoctorReferralDTO::new).collect(Collectors.toList());
    }

    // ++ New method to fetch service referrals for admin ++
    public List<AdminServiceReferralDTO> getAllServiceReferralsForAdmin() {
        // You might want to filter by status here as well, e.g., only "PENDING_PATIENT_BOOKING" 
        // or "PENDING_ADMIN_ACTION" if you add such a status.
        // For now, fetching all INTERNAL_TO_SERVICE referrals and sorting by date.
        List<Referral> referrals = referralRepository.findByReferralType(ReferralType.INTERNAL_TO_SERVICE);

        return referrals.stream()
                .sorted(Comparator.comparing(Referral::getReferralDate, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(AdminServiceReferralDTO::new)
                .collect(Collectors.toList());
    }
    // ++ End of new method ++


    @Transactional
    public Referral updateReferralStatusByAdmin(Long referralId, ReferralStatus newStatus, String adminNotes) {
        Referral referral = getReferralById(referralId); 
        referral.setStatus(newStatus);
        referral.setAdminNotes(adminNotes); // Make sure Referral entity has setAdminNotes
        referralRepository.save(referral);
        return referral;
    }
}