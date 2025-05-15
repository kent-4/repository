package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.ClinicSettings;
import com.clinic.appointment_system.repository.ClinicSettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Locale; // Required for getDisplayName
import java.time.format.TextStyle; // Required for getDisplayName


@Service
public class ClinicSettingsService {

    @Autowired
    private ClinicSettingsRepository clinicSettingsRepository;

    public List<ClinicSettings> getAllSettings() {
        return clinicSettingsRepository.findAllByOrderByIdAsc(); // Assuming this fetches all and you filter in service
    }

    // Method to get settings for a specific day
    public ClinicSettings getClinicHoursForDay(DayOfWeek dayOfWeekEnum) {
        String dayOfWeekString = dayOfWeekEnum.name(); // Example: "MONDAY", "TUESDAY"
        // Adjust if your DB stores it differently, e.g., "Monday"
        // String dayOfWeekString = dayOfWeekEnum.getDisplayName(TextStyle.FULL, Locale.ENGLISH);

        // Ideally, add a direct query in ClinicSettingsRepository: findByDayOfWeekIgnoreCase(String dayName)
        // For now, filtering from all settings:
        return getAllSettings().stream()
                .filter(settings -> settings.getDayOfWeek().equalsIgnoreCase(dayOfWeekString))
                .findFirst()
                .orElse(null);
    }

    public void saveSettings(List<ClinicSettings> settings) {
        clinicSettingsRepository.saveAll(settings);
    }
}