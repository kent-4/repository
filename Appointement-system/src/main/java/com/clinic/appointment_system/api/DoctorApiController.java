package com.clinic.appointment_system.api;

import java.time.LocalDateTime;
import java.util.List;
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

    @GetMapping("/{doctorId}/availability")
    public ResponseEntity<?> getDoctorAvailability(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }

        List<DoctorAvailability> availability = doctorService.getDoctorAvailability(doctorId);
        if (availability.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body("No available slots");
        }

        List<DoctorAvailabilityDTO> availabilityDTOs = availability.stream()
                .map(DoctorAvailabilityDTO::new)
                .collect(Collectors.toList());

        return ResponseEntity.ok(availabilityDTOs);
    }
    
    @GetMapping("/{doctorId}/available-slots")
    public ResponseEntity<?> getDoctorAvailableSlotsByDate(
        @PathVariable Long doctorId,
        @RequestParam("date") String date // Add this parameter
    ) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Doctor not found");
        }

        //  You'll need to parse the 'date' string and use it to filter the availability.
        //  For example, if 'date' is "2025-03-22", you'll need to find the availabilities
        //  for that specific date.  This will likely involve using java.time classes
        //  like LocalDate and filtering the results from doctorService.getDoctorAvailability(doctorId).

        //  For now, let's just return all availability (this is NOT correct, but will show JSON is returned)
        List<DoctorAvailability> availability = doctorService.getDoctorAvailability(doctorId);

        if (availability.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body("No available slots");
        }

        List<DoctorAvailabilityDTO> availabilityDTOs = availability.stream()
                .map(DoctorAvailabilityDTO::new)
                .collect(Collectors.toList());

        return ResponseEntity.ok(availabilityDTOs);
    }


    @GetMapping("/{doctorId}")
    public ResponseEntity<DoctorDTO> getDoctorDetails(@PathVariable Long doctorId) {
        Doctor doctor = doctorService.getDoctorById(doctorId);
        if (doctor == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND); // 404 if doctor doesn't exist
        }

        DoctorDTO doctorDTO = new DoctorDTO(doctor);
        return new ResponseEntity<>(doctorDTO, HttpStatus.OK); // 200 with doctor details
    }

    // --- DTO Classes ---

    // DoctorAvailabilityDTO:  Exposes availability details
    public static class DoctorAvailabilityDTO {
        private Long id;
        private LocalDateTime startTimestamp;
        private LocalDateTime endTimestamp;

        public DoctorAvailabilityDTO(DoctorAvailability availability) {
            this.id = availability.getId();
            this.startTimestamp = availability.getStartTimestamp();
            this.endTimestamp = availability.getEndTimestamp();
        }

        public Long getId() { return id; }
        public LocalDateTime getStartTimestamp() { return startTimestamp; }
        public LocalDateTime getEndTimestamp() { return endTimestamp; }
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