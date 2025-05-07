// Path: Appointement-system/src/main/java/com/clinic/appointment_system/api/DoctorApiController.java
package com.clinic.appointment_system.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorAvailability;
import com.clinic.appointment_system.service.DoctorService;

@RestController
@RequestMapping("/api/doctors")
public class DoctorApiController {

    @Autowired
    private DoctorService doctorService;

    // This endpoint might be less relevant now.
    // It returns specific DoctorAvailability records.
    // Maybe change it to return DoctorScheduleRule or remove it.
    // Keeping it for now, but it returns *only off-days* effectively.
    @GetMapping("/{doctorId}/availability")
    public ResponseEntity<?> getDoctorAvailabilityRecords(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }

        // This now primarily fetches off-day records
        List<DoctorAvailability> availabilityRecords = doctorService.getDoctorOffDays(doctorId);

        if (availabilityRecords.isEmpty()) {
             // Return empty list instead of NO_CONTENT for consistency
            return ResponseEntity.ok(List.of());
           // return ResponseEntity.status(HttpStatus.NO_CONTENT).body("No availability records found (check off-days)");
        }

        List<DoctorAvailabilityDTO> availabilityDTOs = availabilityRecords.stream()
                .map(DoctorAvailabilityDTO::new)
                .collect(Collectors.toList());

        return ResponseEntity.ok(availabilityDTOs);
    }

    // Endpoint to get formatted off-day dates (remains the same)
    @GetMapping("/{doctorId}/off-days")
    public ResponseEntity<?> getDoctorOffDays(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }
        Set<String> offDayDates = doctorService.getDoctorOffDayDates(doctorId);
        return ResponseEntity.ok(offDayDates);
    }

    // *** REFFACTORED Endpoint to get HOURLY slots ***
    @GetMapping("/{doctorId}/available-slots")
    public ResponseEntity<?> getDoctorAvailableSlotsByDate(
        @PathVariable Long doctorId,
        @RequestParam("date") String dateStr // Receive date as String "YYYY-MM-DD"
    ) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }

        LocalDate selectedDate;
        try {
            selectedDate = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            // Basic past date check (service layer already filters future slots)
            if (selectedDate.isBefore(LocalDate.now())) {
                 return ResponseEntity.ok(List.of()); // No slots for past dates
                // Or return bad request:
                // return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Cannot fetch slots for past dates.");
            }
        } catch (DateTimeParseException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid date format. Please use YYYY-MM-DD.");
        }

        // --- MODIFICATION START ---
        // Use the REFACTORED service method to get HOURLY slots for the specific date
        List<DoctorAvailability> hourlySlots = doctorService.getDoctorAvailableSlotsByDate(doctorId, selectedDate);
        // The service method now handles rule lookup, off-day check, past time check, and appointment conflict check.
        // --- MODIFICATION END ---

        // No need to filter past slots here, service layer does it.

        // Map the generated hourly slots (represented by transient DoctorAvailability objects) to DTOs
        List<DoctorAvailabilityDTO> availabilityDTOs = hourlySlots.stream()
                .map(DoctorAvailabilityDTO::new) // Reuse the existing DTO
                .collect(Collectors.toList());

         // Always return 200 OK, even if the list is empty (means no slots available)
        return ResponseEntity.ok(availabilityDTOs);
    }


    // Endpoint to get basic doctor details (remains the same)
    @GetMapping("/{doctorId}")
    public ResponseEntity<DoctorDTO> getDoctorDetails(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        DoctorDTO doctorDTO = new DoctorDTO(doctor);
        return new ResponseEntity<>(doctorDTO, HttpStatus.OK);
    }


    // --- DTO Classes (remain the same) ---

    // DoctorAvailabilityDTO: Can represent the generated hourly slots
    public static class DoctorAvailabilityDTO {
        private Long id; // Will be null for generated hourly slots
        private LocalDateTime startTimestamp;
        private LocalDateTime endTimestamp;
        private boolean isOffDay; // Added to potentially differentiate

        public DoctorAvailabilityDTO(DoctorAvailability availability) {
            this.id = availability.getId(); // Might be null
            this.startTimestamp = availability.getStartTimestamp();
            this.endTimestamp = availability.getEndTimestamp();
            this.isOffDay = availability.isOffDay(); // Include off-day status
        }

        public Long getId() { return id; }
        public LocalDateTime getStartTimestamp() { return startTimestamp; }
        public LocalDateTime getEndTimestamp() { return endTimestamp; }
        public boolean isOffDay() { return isOffDay; } // Getter for off-day
    }

    // DoctorDTO: Exposes doctor details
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