// File: Appointement-system/src/main/java/com/clinic/appointment_system/repository/ServiceResultRepository.java
package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.ServiceResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ServiceResultRepository extends JpaRepository<ServiceResult, Long> {
    Optional<ServiceResult> findByServiceAppointmentId(Long serviceAppointmentId);
}