package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.Appointment;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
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
    
    
}