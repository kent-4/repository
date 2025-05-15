package com.clinic.appointment_system.api;

import com.clinic.appointment_system.dto.AvailableServiceSlotDTO;
import com.clinic.appointment_system.service.ServiceAppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/services")
public class ServiceApiController {

    @Autowired
    private ServiceAppointmentService serviceAppointmentService;

    @GetMapping("/available-slots")
    public ResponseEntity<?> getAvailableServiceSlots(
            @RequestParam("date") String dateStr) {
        LocalDate selectedDate;
        try {
            selectedDate = LocalDate.parse(dateStr); // Expects YYYY-MM-DD
            if (selectedDate.isBefore(LocalDate.now())) {
                return ResponseEntity.ok(List.of()); // No slots for past dates
            }
        } catch (DateTimeParseException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                 .body("Invalid date format. Please use YYYY-MM-DD.");
        }

        List<AvailableServiceSlotDTO> slots = serviceAppointmentService.getAvailableServiceSlotsByDate(selectedDate);
        return ResponseEntity.ok(slots);
    }
}