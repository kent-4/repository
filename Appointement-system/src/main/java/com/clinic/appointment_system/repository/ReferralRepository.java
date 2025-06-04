package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.*; // Import Doctor and Service
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReferralRepository extends JpaRepository<Referral, Long> {

    List<Referral> findByPatientAndStatus(Patient patient, ReferralStatus status);
    List<Referral> findByPatientPatientIdAndStatusIn(Long patientId, List<ReferralStatus> statuses);
    List<Referral> findByOriginatingAppointmentAppointmentId(Long appointmentId);
    
    // Find by EITHER bookedConsultationAppointment or bookedServiceAppointment
    // This is more complex if you want a single method. Let's have two specific ones for now, or use derived query on originating.
    // Optional<Referral> findByBookedConsultationAppointmentAppointmentId(Long bookedAppointmentId);
    // Optional<Referral> findByBookedServiceAppointmentId(Long bookedServiceAppointmentId);


    // Get pending referrals for a patient of a specific type
    List<Referral> findByPatientPatientIdAndStatusAndReferralType(Long patientId, ReferralStatus status, ReferralType type);

    // Get pending referrals for a patient to a specific internal doctor
    List<Referral> findByPatientPatientIdAndStatusAndReferralTypeAndReferredToInternalDoctorDoctorId(
        Long patientId, ReferralStatus status, ReferralType type, Long doctorId
    );
    
    // Get pending referrals for a patient for specific services (more complex due to ManyToMany)
    // This query checks if ANY of the referredToServices match ANY of the provided service IDs
    @Query("SELECT r FROM Referral r JOIN r.referredToServices s WHERE r.patient.patientId = :patientId AND r.status = :status AND r.referralType = :type AND s.id IN :serviceIds")
    List<Referral> findByPatientForServicesAndStatus(
        @Param("patientId") Long patientId, 
        @Param("status") ReferralStatus status, 
        @Param("type") ReferralType type, 
        @Param("serviceIds") List<Long> serviceIds
    );
	List<Referral> findByReferralType(ReferralType internalToService);
}