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
    
    @Query("SELECT a FROM Appointment a WHERE a.status = 'Pending'")
    List<Appointment> findPendingAppointments();
    
    @Query("SELECT a FROM Appointment a WHERE a.status = 'Confirmed'")
    List<Appointment> findConfirmedAppointments();
    
    @Query("SELECT a FROM Appointment a WHERE a.status = 'Cancelled'")
    List<Appointment> findCancelleddAppointments();
    
    @Query("SELECT a FROM Appointment a WHERE a.status = 'Done'")
    List<Appointment> findDoneAppointments();
    
 // New comprehensive filtering method
    @Query("SELECT a FROM Appointment a WHERE a.appointmentDate BETWEEN :startDate AND :endDate " +
           "AND (:doctorId IS NULL OR a.doctor.id = :doctorId) " +
           "AND (:status IS NULL OR a.status = :status)")
    List<Appointment> findWithFilters(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("doctorId") Long doctorId,
        @Param("status") String status
    );
    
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