// Path: Appointement-system/src/main/java/com/clinic/appointment_system/service/DoctorService.java
package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorAvailability;
import com.clinic.appointment_system.model.DoctorScheduleRule; // New import
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.AppointmentRepository; // New import
import com.clinic.appointment_system.repository.DoctorAvailabilityRepository;
import com.clinic.appointment_system.repository.DoctorRepository;
import com.clinic.appointment_system.repository.DoctorScheduleRuleRepository; // New import
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional; // Import Transactional

import java.time.DayOfWeek; // New import
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList; // New import
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private DoctorAvailabilityRepository availabilityRepository;

    // --- New Dependencies ---
    @Autowired
    private DoctorScheduleRuleRepository scheduleRuleRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;
    // --- End New Dependencies ---

    @Autowired
    private UserService userService;

    @Autowired
    private AppointmentService appointmentService; // Kept for getDoctorAppointments
    
    private static final int MAX_SLOT_CAPACITY = 8;

    // Method remains the same as it uses AppointmentService
    public List<Appointment> getDoctorAppointments(Long doctorId, String status, String period, String sort, String searchTerm) {
         // ... (implementation remains the same as provided previously) ...
         // Apply time period filter
        List<Appointment> appointments;
        if (period != null && !period.isEmpty()) {
            switch (period) {
                case "today":
                    appointments = appointmentService.getTodaysAppointments();
                    break;
                case "week":
                    appointments = appointmentService.getCurrentWeekAppointments();
                    break;
                case "month":
                    LocalDateTime now = LocalDateTime.now();
                    appointments = appointmentService.getAppointmentsByMonth(now.getYear(), now.getMonthValue());
                    break;
                default:
                    appointments = appointmentService.findAll();
            }
        } else {
            appointments = appointmentService.findAll();
        }

        // Filter by doctor ID
        appointments = appointments.stream()
                .filter(a -> a.getDoctor().getDoctorId().equals(doctorId))
                .collect(Collectors.toList());

        // Filter by status if provided
        if (status != null && !status.isEmpty()) {
            appointments = appointments.stream()
                    .filter(a -> status.equalsIgnoreCase(a.getStatus())) // Use equalsIgnoreCase
                    .collect(Collectors.toList());
        }

        // Apply search filter if term is provided
        if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            String searchLower = searchTerm.toLowerCase().trim();
            appointments = appointments.stream()
                    .filter(a -> (a.getPatient().getFirstName().toLowerCase().contains(searchLower) ||
                                  a.getPatient().getLastName().toLowerCase().contains(searchLower) ||
                                  (a.getReason() != null && a.getReason().toLowerCase().contains(searchLower))))
                    .collect(Collectors.toList());
        }

        // Apply sorting
        sortAppointments(appointments, sort);

        return appointments;
    }

    // Helper method for sorting (remains the same)
    private void sortAppointments(List<Appointment> appointments, String sort) {
        if ("oldest".equals(sort)) {
            appointments.sort((a1, a2) -> a1.getAppointmentDate().compareTo(a2.getAppointmentDate()));
        } else {
            appointments.sort((a1, a2) -> a2.getAppointmentDate().compareTo(a1.getAppointmentDate()));
        }
    }

    // Method remains the same
    public Doctor findDoctorByEmail(String email) {
        Optional<User> user = userService.findByEmail(email);
        if (user.isEmpty() || !user.get().getRole().equals("DOCTOR")) {
            return null;
        }
        return doctorRepository.findById(user.get().getRelatedId()).orElse(null);
    }

    // Method remains the same for setting specific off-days
    @Transactional // Add transactional
    public void saveDoctorOffDay(Long doctorId, LocalDateTime date) {
        Doctor doctor = getDoctorById(doctorId);
        if (doctor != null) {
            // Check if an off-day entry already exists for this specific date to avoid duplicates
             LocalDate specificDate = date.toLocalDate();
            boolean exists = availabilityRepository.findByDoctorDoctorId(doctorId).stream()
                .filter(DoctorAvailability::isOffDay)
                .anyMatch(slot -> slot.getStartTimestamp().toLocalDate().equals(specificDate));

             if (!exists) {
                DoctorAvailability offDay = new DoctorAvailability();
                offDay.setDoctor(doctor);
                // Ensure it covers the entire day precisely
                offDay.setStartTimestamp(specificDate.atStartOfDay()); // Start of the day 00:00:00
                offDay.setEndTimestamp(specificDate.plusDays(1).atStartOfDay().minusNanos(1)); // End of the day 23:59:59.999...
                offDay.setOffDay(true);
                availabilityRepository.save(offDay);
            } else {
                 System.out.println("Off day already exists for doctor " + doctorId + " on " + specificDate);
             }
        }
    }


    // Method remains the same
    public List<DoctorAvailability> getDoctorOffDays(Long doctorId) {
        return availabilityRepository.findByDoctorDoctorIdAndIsOffDay(doctorId, true);
    }

    // Method remains the same
    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }

    // Method remains the same
    @Transactional // Add transactional
    public void saveDoctor(Doctor doctor) {
        doctorRepository.save(doctor);
    }

    // Method remains the same
    public List<Doctor> getDoctorsBySpecialization(String specialization) {
        return doctorRepository.findBySpecialization(specialization);
    }

    // --- REMOVED ---
    // public void saveDoctorAvailability(DoctorAvailability availability) {
    //     availabilityRepository.save(availability);
    // }
    // --- END REMOVED ---

    // Method remains the same
    public Doctor getDoctorById(Long doctorId) {
        Optional<Doctor> doctorOptional = doctorRepository.findById(doctorId);
        return doctorOptional.orElse(null);
    }
    
    public Optional<DoctorScheduleRule> getDoctorScheduleRuleByDay(Long doctorId, DayOfWeek dayOfWeek) {
        return scheduleRuleRepository.findByDoctorDoctorIdAndDayOfWeek(doctorId, dayOfWeek);
    }

    // --- New Methods for Schedule Rules ---
    @Transactional
    public DoctorScheduleRule saveScheduleRule(DoctorScheduleRule rule) {
        // Optional: Add validation (e.g., startTime < endTime)
        if (rule.getStartTime() != null && rule.getEndTime() != null && rule.getStartTime().isAfter(rule.getEndTime())) {
            throw new IllegalArgumentException("Start time must be before end time for schedule rule.");
        }
        // Ensure the doctor is set if provided separately
        if(rule.getDoctor() == null && rule.getId() != null) { // If updating an existing rule without doctor obj
             DoctorScheduleRule existingRule = scheduleRuleRepository.findById(rule.getId()).orElse(null);
             if(existingRule != null) rule.setDoctor(existingRule.getDoctor());
        }
        return scheduleRuleRepository.save(rule);
    }

    @Transactional
    public void deleteScheduleRule(Long ruleId) {
        scheduleRuleRepository.deleteById(ruleId);
    }

     @Transactional // Ensure transaction for delete operation
    public void deleteScheduleRuleByDay(Long doctorId, DayOfWeek dayOfWeek) {
        scheduleRuleRepository.deleteByDoctorDoctorIdAndDayOfWeek(doctorId, dayOfWeek);
    }

    public List<DoctorScheduleRule> getDoctorScheduleRules(Long doctorId) {
        return scheduleRuleRepository.findByDoctorDoctorId(doctorId);
    }

    public Optional<DoctorScheduleRule> getDoctorScheduleRuleById(Long ruleId) {
        return scheduleRuleRepository.findById(ruleId);
    }
    // --- End New Methods ---

 // --- Refactored Method to Generate Hourly Slots with Capacity ---
    public List<DoctorAvailability> getDoctorAvailableSlotsByDate(Long doctorId, LocalDate date) {
        List<DoctorAvailability> availableHourlySlots = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        DayOfWeek dayOfWeek = date.getDayOfWeek();

        // 1. Check if the specific date is marked as an off-day (remains the same)
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay().minusNanos(1);
        boolean isOffDay = availabilityRepository.findByDoctorDoctorIdAndStartTimestampBetween(doctorId, startOfDay, endOfDay)
            .stream()
            .anyMatch(DoctorAvailability::isOffDay);

        if (isOffDay) {
            return availableHourlySlots; // Return empty list if it's an off-day
        }

        // 2. Find the schedule rule (remains the same)
        Optional<DoctorScheduleRule> ruleOpt = scheduleRuleRepository.findByDoctorDoctorIdAndDayOfWeek(doctorId, dayOfWeek);

        if (ruleOpt.isPresent()) {
            DoctorScheduleRule rule = ruleOpt.get();
            LocalTime currentStartTime = rule.getStartTime();
            LocalTime ruleEndTime = rule.getEndTime();
            Doctor doctor = rule.getDoctor();

            // 3. Generate hourly slots based on the rule
            while (currentStartTime.isBefore(ruleEndTime)) {
                LocalTime currentEndTime = currentStartTime.plusHours(1);
                if (currentEndTime.isAfter(ruleEndTime)) {
                    currentEndTime = ruleEndTime;
                }

                LocalDateTime slotStartDateTime = date.atTime(currentStartTime);
                LocalDateTime slotEndDateTime = date.atTime(currentEndTime);

                // 4. Check if the slot is in the future (remains the same)
                if (slotStartDateTime.isAfter(now)) {

                    // --- MODIFICATION START: Check booking count against capacity ---
                    // 5. Count existing non-cancelled appointments for this specific start time
                    long currentBookings = appointmentRepository.countByDoctorDoctorIdAndAppointmentDateExcludingCancelled(doctorId, slotStartDateTime);

                    // 6. Check if the slot has capacity
                    if (currentBookings < MAX_SLOT_CAPACITY) {
                         // Create a transient DoctorAvailability object to represent the available slot
                        DoctorAvailability hourlySlot = new DoctorAvailability();
                        hourlySlot.setDoctor(doctor);
                        hourlySlot.setStartTimestamp(slotStartDateTime);
                        hourlySlot.setEndTimestamp(slotEndDateTime);
                        hourlySlot.setOffDay(false);
                        // Optional: You could add remaining capacity to the DTO if needed
                        // hourlySlot.setRemainingCapacity(MAX_SLOT_CAPACITY - currentBookings); // Would require adding field to DTO
                        availableHourlySlots.add(hourlySlot);
                    }
                    // --- MODIFICATION END ---
                }

                // Move to the next hour (remains the same)
                currentStartTime = currentEndTime;
                if (!currentStartTime.isBefore(ruleEndTime)) {
                    break;
                }
            }
        }

        return availableHourlySlots;
    }
    // --- End Refactored Method ---

    // Method remains the same (fetches specific off-day records)
    public Set<String> getDoctorOffDayDates(Long doctorId) {
        List<DoctorAvailability> offDays = availabilityRepository.findByDoctorDoctorIdAndIsOffDay(doctorId, true);
        DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE; // YYYY-MM-DD
        return offDays.stream()
                      .map(slot -> slot.getStartTimestamp().toLocalDate().format(formatter))
                      .collect(Collectors.toSet());
    }
}