// File: Appointement-system/src/main/java/com/clinic/appointment_system/repository/ServiceResultParameterRepository.java
package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.ServiceResultParameter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// While many operations might be cascaded from ServiceResult,
// having a repository can be useful for direct queries if needed later.
@Repository
public interface ServiceResultParameterRepository extends JpaRepository<ServiceResultParameter, Long> {
    // List<ServiceResultParameter> findByServiceResultId(Long serviceResultId); // Example
}