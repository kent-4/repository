// Path: Appointement-system/src/main/java/com/clinic/appointment_system/api/DoctorApiController.java
package com.clinic.appointment_system.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
// Removed: java.util.stream.Collectors; // No longer needed here for DTO mapping
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.clinic.appointment_system.dto.DoctorDisplaySlotDTO; // Import the new DTO
import com.clinic.appointment_system.dto.DoctorScheduleRuleDTO;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorAvailability; // Keep for other DTO if still used
import com.clinic.appointment_system.model.DoctorScheduleRule;
import com.clinic.appointment_system.service.DoctorService;

@RestController
@RequestMapping("/api/doctors")
public class DoctorApiController {

    @Autowired
    private DoctorService doctorService;

    // ... (getDoctorAvailabilityRecords and getDoctorOffDays methods remain the same) ...

    @GetMapping("/{doctorId}/availability")
    public ResponseEntity<?> getDoctorAvailabilityRecords(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }
        List<DoctorAvailability> availabilityRecords = doctorService.getDoctorOffDays(doctorId);
        if (availabilityRecords.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        // This DTO might need adjustment if it's only for off-days or change how it's used
        List<OldDoctorAvailabilityDTO> availabilityDTOs = availabilityRecords.stream()
                .map(OldDoctorAvailabilityDTO::new) 
                .collect(java.util.stream.Collectors.toList()); // Explicit collector
        return ResponseEntity.ok(availabilityDTOs);
    }

    @GetMapping("/{doctorId}/off-days")
    public ResponseEntity<?> getDoctorOffDays(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }
        Set<String> offDayDates = doctorService.getDoctorOffDayDates(doctorId);
        return ResponseEntity.ok(offDayDates);
    }
    
    // Endpoint to get HOURLY slots with capacity
    @GetMapping("/{doctorId}/available-slots")
    public ResponseEntity<?> getDoctorAvailableSlotsByDate(
        @PathVariable Long doctorId,
        @RequestParam("date") String dateStr) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }

        LocalDate selectedDate;
        try {
            selectedDate = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            if (selectedDate.isBefore(LocalDate.now())) {
                 return ResponseEntity.ok(List.of()); 
            }
        } catch (DateTimeParseException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid date format. Please use yyyy-MM-dd.");
        }

        // Use the service method that returns List<DoctorDisplaySlotDTO>
        List<DoctorDisplaySlotDTO> hourlySlotsWithCapacity = doctorService.getDoctorAvailableSlotsByDate(doctorId, selectedDate);
        
        return ResponseEntity.ok(hourlySlotsWithCapacity); // Directly return the DTO list from service
    }
    
 // NEW ENDPOINT for schedule rules
    @GetMapping("/{doctorId}/schedule-rules")
    public ResponseEntity<?> getDoctorScheduleRules(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }
        List<DoctorScheduleRule> scheduleRules = doctorService.getDoctorScheduleRules(doctorId);
        // Convert to DTOs
        List<DoctorScheduleRuleDTO> scheduleRulesDTOs = scheduleRules.stream()
                                                                    .map(DoctorScheduleRuleDTO::new)
                                                                    .collect(Collectors.toList());
        return ResponseEntity.ok(scheduleRulesDTOs);
    }

    @GetMapping("/{doctorId}")
    public ResponseEntity<DoctorDTO> getDoctorDetails(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        DoctorDTO doctorDTO = new DoctorDTO(doctor);
        return new ResponseEntity<>(doctorDTO, HttpStatus.OK);
    }

    // This DTO might be an old one or used elsewhere. Renaming for clarity.
    // If it's not used elsewhere for available slots, it can be removed or refactored.
    public static class OldDoctorAvailabilityDTO {
        private Long id; 
        private LocalDateTime startTimestamp;
        private LocalDateTime endTimestamp;
        private boolean isOffDay; 

        public OldDoctorAvailabilityDTO(DoctorAvailability availability) {
            this.id = availability.getId(); 
            this.startTimestamp = availability.getStartTimestamp();
            this.endTimestamp = availability.getEndTimestamp();
            this.isOffDay = availability.isOffDay(); 
        }

        public Long getId() { return id; }
        public LocalDateTime getStartTimestamp() { return startTimestamp; }
        public LocalDateTime getEndTimestamp() { return endTimestamp; }
        public boolean isOffDay() { return isOffDay; } 
    }

    public static class DoctorDTO {
        private Long doctorId;
        private String firstName;
        private String lastName;
        private String specialization;

        public DoctorDTO(Doctor doctor) {
            this.doctorId = doctor.getDoctorId();
            this.firstName = doctor.getFirstName();
            this.lastName = doctor.getLastName();
            this.specialization = doctor.getSpecialization();
        }

        public Long getDoctorId() { return doctorId; }
        public String getFirstName() { return firstName; }
        public String getLastName() { return lastName; }
        public String getSpecialization() { return specialization; }
    }
}