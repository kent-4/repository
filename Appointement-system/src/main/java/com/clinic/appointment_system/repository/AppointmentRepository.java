package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.Appointment;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

	List<Appointment> findByStatus(String status);

    List<Appointment> findByStatusEquals(String status);
    
 // Find appointments with specific statuses before a given date
    List<Appointment> findAllByStatusInAndAppointmentDateBefore(List<String> statuses, LocalDateTime cutoffDate);
    
    List<Appointment> findByPatientPatientIdOrderByAppointmentDateDesc(Long patientId);
    
    List<Appointment> findByRequiresServiceBookingFollowUpTrueOrderByServiceRecommendationTimestampDesc();

    List<Appointment> findByInternalReferralStatusInOrderByServiceRecommendationTimestampDesc(List<String> statuses);

    

    @Query("SELECT a FROM Appointment a WHERE a.status = 'Pending'")
    List<Appointment> findPendingAppointments();

    @Query("SELECT a FROM Appointment a WHERE a.status = 'Confirmed'")
    List<Appointment> findConfirmedAppointments();

    @Query("SELECT a FROM Appointment a WHERE a.status = 'Cancelled'")
    List<Appointment> findCancelleddAppointments();

    @Query("SELECT a FROM Appointment a WHERE a.status = 'Done'")
    List<Appointment> findDoneAppointments();
    
    
    @Query("SELECT count(a) FROM Appointment a WHERE a.status = :status")
    long countByStatus(@Param("status") String status);
    
    @Query("SELECT COUNT(a) FROM Appointment a WHERE a.doctor.doctorId = :doctorId AND a.appointmentDate = :appointmentDate AND a.status <> 'Cancelled' AND a.status <> 'No Show'") // Added No Show exclusion
    long countByDoctorDoctorIdAndAppointmentDateExcludingCancelled(
        @Param("doctorId") Long doctorId,
        @Param("appointmentDate") LocalDateTime appointmentDate
    );

    // --- MODIFIED comprehensive filtering method ---
    @Query("SELECT a FROM Appointment a WHERE " +
           "(:startDate IS NULL OR a.appointmentDate >= :startDate) " + // Check if startDate is null OR condition applies
           "AND (:endDate IS NULL OR a.appointmentDate <= :endDate) " +   // Check if endDate is null OR condition applies
           "AND (:doctorId IS NULL OR a.doctor.id = :doctorId) " +       // Existing optional filter
           "AND (:status IS NULL OR a.status = :status)")                // Existing optional filter
    List<Appointment> findWithFilters(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("doctorId") Long doctorId,
        @Param("status") String status
    );
    // --- END MODIFICATION ---

    // Upcoming appointments within time window
    @Query("SELECT a FROM Appointment a WHERE a.appointmentDate BETWEEN :now AND :future")
    List<Appointment> findUpcomingAppointments(
        @Param("now") LocalDateTime now,
        @Param("future") LocalDateTime future
    );

    // Appointments by specific month and year
    @Query("SELECT a FROM Appointment a WHERE MONTH(a.appointmentDate) = :month AND YEAR(a.appointmentDate) = :year")
    List<Appointment> findByMonthAndYear(@Param("month") int month, @Param("year") int year);

}