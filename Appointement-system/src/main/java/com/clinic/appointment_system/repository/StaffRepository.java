// Appointement-system/src/main/java/com/clinic/appointment_system/repository/StaffRepository.java
package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface StaffRepository extends JpaRepository<Staff, Long> {
    Optional<Staff> findByUserAccount(User userAccount);
    Optional<Staff> findByUserAccountId(Long userId);
}