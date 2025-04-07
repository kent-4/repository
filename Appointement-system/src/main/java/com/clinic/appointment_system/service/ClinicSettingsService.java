package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.ClinicSettings;
import com.clinic.appointment_system.repository.ClinicSettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClinicSettingsService {

    @Autowired
    private ClinicSettingsRepository clinicSettingsRepository;

    public List<ClinicSettings> getAllSettings() {
        return clinicSettingsRepository.findAllByOrderByIdAsc();
    }

    public void saveSettings(List<ClinicSettings> settings) {
        clinicSettingsRepository.saveAll(settings);
    }
}
