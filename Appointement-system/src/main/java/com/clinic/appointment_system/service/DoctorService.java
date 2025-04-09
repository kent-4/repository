package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorAvailability;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.DoctorAvailabilityRepository;
import com.clinic.appointment_system.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private DoctorAvailabilityRepository availabilityRepository;

    @Autowired
    private UserService userService;
    
    @Autowired
    private AppointmentService appointmentService;
    
    /**
     * Get doctor's appointments with filtering, searching, and sorting options
     * 
     * @param doctorId The ID of the doctor
     * @param status Filter by appointment status (optional)
     * @param period Filter by time period (today, week, month)
     * @param sort Sort order (newest or oldest)
     * @param searchTerm Search term for patient name or reason
     * @return List of filtered and sorted appointments
     */
    public List<Appointment> getDoctorAppointments(Long doctorId, String status, String period, String sort, String searchTerm) {
        List<Appointment> appointments;
        
        // Apply time period filter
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
                    .filter(a -> status.equals(a.getStatus()))
                    .collect(Collectors.toList());
        }
        
        // Apply search filter if term is provided
        if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            String searchLower = searchTerm.toLowerCase().trim();
            appointments = appointments.stream()
                    .filter(a -> {
                        // Search in patient name
                        String patientName = a.getPatient().getFirstName() + " " + a.getPatient().getLastName();
                        if (patientName.toLowerCase().contains(searchLower)) {
                            return true;
                        }
                        
                        // Search in reason
                        if (a.getReason() != null && a.getReason().toLowerCase().contains(searchLower)) {
                            return true;
                        }
                        
                        return false;
                    })
                    .collect(Collectors.toList());
        }
        
        // Apply sorting
        sortAppointments(appointments, sort);
        
        return appointments;
    }
    
    /**
     * Sort appointments based on the provided sort order
     * 
     * @param appointments List of appointments to sort
     * @param sort Sort order (oldest or newest)
     */
    private void sortAppointments(List<Appointment> appointments, String sort) {
        if ("oldest".equals(sort)) {
            // Sort by appointment date (ascending)
            appointments.sort((a1, a2) -> a1.getAppointmentDate().compareTo(a2.getAppointmentDate()));
        } else {
            // Default: newest first (descending)
            appointments.sort((a1, a2) -> a2.getAppointmentDate().compareTo(a1.getAppointmentDate()));
        }
    }
    
    // All other methods remain the same
    
    public Doctor findDoctorByEmail(String email) {
        Optional<User> user = userService.findByEmail(email);

        if (user.isEmpty() || !user.get().getRole().equals("DOCTOR")) {
            return null;
        }

        return doctorRepository.findById(user.get().getRelatedId()).orElse(null);
    }
    
    public void saveDoctorOffDay(Long doctorId, LocalDateTime date) {
        Doctor doctor = getDoctorById(doctorId);
        if (doctor != null) {
            DoctorAvailability offDay = new DoctorAvailability();
            offDay.setDoctor(doctor);
            offDay.setStartTimestamp(date.with(LocalTime.MIN));
            offDay.setEndTimestamp(date.with(LocalTime.MAX));
            offDay.setOffDay(true);
            availabilityRepository.save(offDay);
        }
    }

    public List<DoctorAvailability> getDoctorOffDays(Long doctorId) {
        return availabilityRepository.findByDoctorDoctorIdAndIsOffDay(doctorId, true);
    }

    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }

    public void saveDoctor(Doctor doctor) {
        doctorRepository.save(doctor);
    }

    public List<Doctor> getDoctorsBySpecialization(String specialization) {
        return doctorRepository.findBySpecialization(specialization);
    }

    public List<DoctorAvailability> getDoctorAvailability(Long doctorId) {
        return availabilityRepository.findByDoctorDoctorId(doctorId);
    }

    public void saveDoctorAvailability(DoctorAvailability availability) {
        availabilityRepository.save(availability);
    }

    public List<DoctorAvailability> getDoctorAvailableSlots(Long doctorId, LocalDateTime start, LocalDateTime end) {
        return availabilityRepository.findByStartTimestampBetween(start, end);
    }

    public List<DoctorAvailability> getDoctorAvailableSlots(Long doctorId) {
        return availabilityRepository.findByDoctorDoctorId(doctorId);
    }

    public Doctor getDoctorById(Long doctorId) {
        Optional<Doctor> doctorOptional = doctorRepository.findById(doctorId);
        return doctorOptional.orElse(null);
    }
}