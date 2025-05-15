package com.clinic.appointment_system.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.clinic.appointment_system.model.ClinicSettings;

@Repository
public interface ClinicSettingsRepository extends JpaRepository<ClinicSettings, Long> {
    List<ClinicSettings> findAllByOrderByIdAsc();
    Optional<ClinicSettings> findByDayOfWeekIgnoreCase(String dayOfWeek);
}
