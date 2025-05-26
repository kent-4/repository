package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.DoctorScheduleRule;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Data
@NoArgsConstructor
public class DoctorScheduleRuleDTO {
    private Long id;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    // Note: We are intentionally NOT including the 'Doctor doctor' field
    // from DoctorScheduleRule to prevent the circular dependency.
    // The client already knows the doctorId from the API path.

    public DoctorScheduleRuleDTO(DoctorScheduleRule rule) {
        this.id = rule.getId();
        this.dayOfWeek = rule.getDayOfWeek();
        this.startTime = rule.getStartTime();
        this.endTime = rule.getEndTime();
    }
}