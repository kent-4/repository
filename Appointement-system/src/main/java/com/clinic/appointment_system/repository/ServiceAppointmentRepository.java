package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.dto.ServiceAppointmentDTO;
import com.clinic.appointment_system.model.ServiceAppointment;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceAppointmentRepository extends JpaRepository<ServiceAppointment, Long> {
	
	// Find service appointments with specific statuses before a given date
    List<ServiceAppointment> findAllByStatusInAndAppointmentDateBefore(List<String> statuses, LocalDateTime cutoffDate);
    
    List<ServiceAppointment> findByPatientPatientIdOrderByAppointmentDateDesc(Long patientId);
    
    @Query("SELECT COUNT(sa) FROM ServiceAppointment sa WHERE sa.appointmentDate = :slotStartDateTime AND sa.status IN ('Pending', 'Confirmed')")
    long countActiveServicesForSlot(@Param("slotStartDateTime") LocalDateTime slotStartDateTime);

    List<ServiceAppointment> findByAppointmentDateAndStatusIn(LocalDateTime appointmentDate, List<String> statuses);
	
	
	@Query("SELECT new com.clinic.appointment_system.dto.ServiceAppointmentDTO(" +
		       "sa.id, p.firstName, p.lastName, p.email, " +
		       "s.name, s.id, sa.appointmentDate, sa.status) " +
		       "FROM ServiceAppointment sa " +
		       "JOIN sa.patient p " +
		       "JOIN sa.services s " +
		       "WHERE s.id = :serviceId AND sa.status = :status")
		List<ServiceAppointmentDTO> findServiceAppointmentsByServiceIdAndStatus(
		       @Param("serviceId") Long serviceId, 
		       @Param("status") String status);
	
	@Query("SELECT new com.clinic.appointment_system.dto.ServiceAppointmentDTO(" +
		       "sa.id, p.firstName, p.lastName, p.email, " +
		       "s.name, s.id, sa.appointmentDate, sa.status) " +
		       "FROM ServiceAppointment sa " +
		       "JOIN sa.patient p " +
		       "JOIN sa.services s " +
		       "WHERE s.id = :serviceId")
		List<ServiceAppointmentDTO> findAppointmentsByServiceId(@Param("serviceId") Long serviceId);
	
	@Query("SELECT new com.clinic.appointment_system.dto.ServiceAppointmentDTO(" +
		       "sa.id, p.firstName, p.lastName, p.email, " +
		       "s.name, s.id, sa.appointmentDate, sa.status) " +
		       "FROM ServiceAppointment sa " +
		       "JOIN sa.patient p " +
		       "JOIN sa.services s " +
		       "WHERE sa.status = :status")
		List<ServiceAppointmentDTO> findServiceAppointmentsByStatus(@Param("status") String status);

		@Query("SELECT new com.clinic.appointment_system.dto.ServiceAppointmentDTO(" +
		       "sa.id, p.firstName, p.lastName, p.email, " +
		       "s.name, s.id, sa.appointmentDate, sa.status) " +
		       "FROM ServiceAppointment sa " +
		       "JOIN sa.patient p " +
		       "JOIN sa.services s")
		List<ServiceAppointmentDTO> findAllServiceAppointments();
}