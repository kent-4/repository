package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.DoctorAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, Long> {
    List<DoctorAvailability> findByDoctorDoctorId(Long doctorId);
    List<DoctorAvailability> findByStartTimestampBetween(LocalDateTime start, LocalDateTime end);
    List<DoctorAvailability> findByDoctorDoctorIdAndStartTimestampBetween(Long doctorId, LocalDateTime start, LocalDateTime end);
    List<DoctorAvailability> findByDoctorDoctorIdAndIsOffDay(Long doctorId, boolean isOffDay);

}
