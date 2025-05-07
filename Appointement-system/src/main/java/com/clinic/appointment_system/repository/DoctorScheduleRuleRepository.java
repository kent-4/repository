package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorScheduleRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorScheduleRuleRepository extends JpaRepository<DoctorScheduleRule, Long> {

    List<DoctorScheduleRule> findByDoctor(Doctor doctor);

    List<DoctorScheduleRule> findByDoctorDoctorId(Long doctorId);

    Optional<DoctorScheduleRule> findByDoctorDoctorIdAndDayOfWeek(Long doctorId, DayOfWeek dayOfWeek);

    void deleteByDoctorDoctorIdAndDayOfWeek(Long doctorId, DayOfWeek dayOfWeek);
}