// File: Appointement-system/src/main/java/com/clinic/appointment_system/repository/ServiceAppointmentRepository.java
package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.dto.ServiceAppointmentDTO; // Keep if other methods still use it or if you plan to
import com.clinic.appointment_system.model.ServiceAppointment;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceAppointmentRepository extends JpaRepository<ServiceAppointment, Long> {
	
	List<ServiceAppointment> findByAssignedStaffId(Long assignedStaffUserId);
	Optional<ServiceAppointment> findByIdAndAssignedStaffId(Long id, Long assignedStaffUserId);
    List<ServiceAppointment> findAllByStatusInAndAppointmentDateBefore(List<String> statuses, LocalDateTime cutoffDate);
    List<ServiceAppointment> findByPatientPatientIdOrderByAppointmentDateDesc(Long patientId);
    
    @Query("SELECT COUNT(sa) FROM ServiceAppointment sa WHERE sa.appointmentDate = :slotStartDateTime AND sa.status IN ('Pending', 'Confirmed')")
    long countActiveServicesForSlot(@Param("slotStartDateTime") LocalDateTime slotStartDateTime);

    List<ServiceAppointment> findByAppointmentDateAndStatusIn(LocalDateTime appointmentDate, List<String> statuses);
	
	// MODIFIED METHOD: Returns entities, not DTOs directly from query
	@Query("SELECT sa " + // Select the ServiceAppointment entity
		       "FROM ServiceAppointment sa " +
		       "JOIN sa.patient p " +        // Patient details can be accessed via sa.getPatient()
		       "JOIN sa.services s " +      // Service details can be accessed via sa.getServices()
		       "WHERE s.id = :serviceId AND sa.status = :status")
	List<ServiceAppointment> findServiceAppointmentEntitiesByServiceIdAndStatus( // Changed method name and return type
		       @Param("serviceId") Long serviceId, 
		       @Param("status") String status);
	
	// MODIFIED METHOD (Example for another query, apply this pattern to others if they fail)
	@Query("SELECT sa " +
		       "FROM ServiceAppointment sa " +
		       "JOIN sa.patient p " +
		       "JOIN sa.services s " +
		       "WHERE s.id = :serviceId")
	List<ServiceAppointment> findServiceAppointmentEntitiesByServiceId(@Param("serviceId") Long serviceId); // Changed
	
	// MODIFIED METHOD
	@Query("SELECT sa " +
		       "FROM ServiceAppointment sa " +
		       "JOIN sa.patient p " +
		       "JOIN sa.services s " +
		       "WHERE sa.status = :status")
	List<ServiceAppointment> findServiceAppointmentEntitiesByStatus(@Param("status") String status); // Changed

    // MODIFIED METHOD: This one is more complex due to multiple services and staff.
    // Fetching entities and then mapping is safer.
	@Query("SELECT DISTINCT sa " + // Use DISTINCT to avoid duplicates if an appointment has multiple services causing multiple rows from 'JOIN sa.services s'
		       "FROM ServiceAppointment sa " +
		       "JOIN FETCH sa.patient p " +            // JOIN FETCH to eager load patient
		       "JOIN FETCH sa.services s " +          // JOIN FETCH to eager load services (still might get duplicates if not handled)
		       "LEFT JOIN FETCH sa.assignedStaff asu") // LEFT JOIN FETCH for staff
	List<ServiceAppointment> findAllServiceAppointmentEntitiesWithDetails(); // Changed
}