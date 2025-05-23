package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.ServiceRepository;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository appointmentRepository;
    
    @Autowired
    private ServiceRepository serviceRepository;

    public Appointment saveAppointment(Appointment appointment) {
        if (appointment.getAppointmentDate() == null) {
            throw new IllegalArgumentException("Appointment date is required.");
        }
        
        // Set created timestamp if it's a new appointment
        if (appointment.getAppointmentId() == null) {
            appointment.setCreatedAt(LocalDateTime.now());
        }
        
        return appointmentRepository.save(appointment);
    }
    
    public Appointment confirmAppointment(Long id) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(id);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            appointment.setStatus("Confirmed");
            appointment.setConfirmedAt(LocalDateTime.now());
            return appointmentRepository.save(appointment);
        }
        throw new IllegalArgumentException("Appointment not found with ID: " + id);
    }
    
    public Appointment markAppointmentDone(Long id) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(id);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();

            // Check if the appointment is 'Confirmed'
            if (!"Confirmed".equalsIgnoreCase(appointment.getStatus())) {
                throw new IllegalStateException("Only 'Confirmed' appointments can be marked as 'Done'. Current status: " + appointment.getStatus());
            }

            // New logic: Check if the appointment date is today
            if (!appointment.getAppointmentDate().toLocalDate().equals(LocalDate.now())) {
                throw new IllegalStateException("Appointments can only be marked as 'Done' on the day of the appointment. Appointment date: " + appointment.getAppointmentDate().toLocalDate() + ", Current date: " + LocalDate.now());
            }

            appointment.setStatus("Done");
            appointment.setCompletedAt(LocalDateTime.now());
            return appointmentRepository.save(appointment);
        }
        throw new IllegalArgumentException("Appointment not found with ID: " + id);
    }
    
    
    @Transactional // Add if not present
    public Appointment markAppointmentNoShow(Long id) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(id);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            // Allow marking Confirmed appointments as No Show, ideally after the appointment time
            if (!"Confirmed".equalsIgnoreCase(appointment.getStatus())) {
                 throw new IllegalStateException("Only Confirmed appointments can be marked as No Show. Current status: " + appointment.getStatus());
            }
             // Optional: Add check if appointment date is actually in the past
            // if (appointment.getAppointmentDate().isAfter(LocalDateTime.now())) {
            //     throw new IllegalStateException("Cannot mark a future appointment as No Show.");
            // }
            appointment.setStatus("No Show");
            // Optional: Add a specific timestamp field if needed
            // appointment.setNoShowAt(LocalDateTime.now());
            return appointmentRepository.save(appointment);
        }
        throw new IllegalArgumentException("Appointment not found with ID: " + id);
    }
    
    
    @Transactional
    public Appointment saveDoctorFindingsAndReferral(Long appointmentId, String findings, List<Long> recommendedServiceIds, String doctorReferralNotes, boolean alertStaffForBooking, Doctor currentDoctor) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));

        if (currentDoctor != null && !appointment.getDoctor().getDoctorId().equals(currentDoctor.getDoctorId())) {
            throw new AccessDeniedException("You are not authorized to add findings to this appointment.");
        }

        String status = appointment.getStatus();
        if (!("Confirmed".equalsIgnoreCase(status))) {
            throw new IllegalStateException("Findings and referrals can only be processed for 'Confirmed' appointments. Current status: " + status);
        }

        appointment.setDoctorFindings(findings);
        appointment.setDoctorReferralNotes(doctorReferralNotes);

        List<com.clinic.appointment_system.model.Service> servicesToRecommend = new ArrayList<>();
        if (recommendedServiceIds != null && !recommendedServiceIds.isEmpty()) {
            servicesToRecommend = serviceRepository.findAllById(recommendedServiceIds);
        }
        appointment.setRecommendedServices(servicesToRecommend); // Set the list of Service entities

        if (alertStaffForBooking && !servicesToRecommend.isEmpty()) {
            appointment.setRequiresServiceBookingFollowUp(true);
            appointment.setInternalReferralStatus("Pending Staff Action");
            appointment.setServiceRecommendationTimestamp(LocalDateTime.now());
        } else if (alertStaffForBooking && servicesToRecommend.isEmpty()) {
            // If alert is checked but no services selected, it's ambiguous.
            // Maybe set requiresServiceBookingFollowUp to false or a specific status.
            // For now, we'll only make it a pending follow-up if services ARE recommended.
            appointment.setRequiresServiceBookingFollowUp(false); 
        }
        // If alertStaffForBooking is false, don't change existing follow-up flags unless explicitly needed.

        return appointmentRepository.save(appointment);
    }
    
    /**
     * Saves or updates the doctor's findings for a given appointment.
     *
     * @param appointmentId The ID of the appointment.
     * @param findings The findings text from the doctor.
     * @param currentDoctor The currently authenticated doctor, for authorization.
     * @return The updated Appointment object.
     * @throws IllegalArgumentException if appointment not found.
     * @throws AccessDeniedException if the doctor is not authorized.
     * @throws IllegalStateException if findings cannot be added to an appointment with its current status.
     */
    @Transactional
    public Appointment saveDoctorFindings(Long appointmentId, String findings, Doctor currentDoctor) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));

        // Authorization: Ensure the logged-in doctor is the one assigned to this appointment.
        if (currentDoctor != null && !appointment.getDoctor().getDoctorId().equals(currentDoctor.getDoctorId())) {
            throw new AccessDeniedException("You are not authorized to add findings to this appointment.");
        }

        // Business Rule: Allow findings to be added/edited for 'Confirmed', 'Done', 'Missed', or 'No Show' appointments.
        // You can adjust these statuses as per your clinic's workflow.
        String status = appointment.getStatus();
        if (!("Confirmed".equalsIgnoreCase(status) )) {
            throw new IllegalStateException("Findings can only be added/edited for Confirmed appointments. Current status: " + status);
        }

        appointment.setDoctorFindings(findings);
        return appointmentRepository.save(appointment);
    }

    public Optional<Appointment> findById(Long id) {
        return appointmentRepository.findById(id);
    }

    public List<Appointment> findAll() {
        return appointmentRepository.findAll();
    }

    public void deleteAppointment(Long id) {
        appointmentRepository.deleteById(id);
    }
    
    // Add methods for different appointment statuses
    public List<Appointment> getPendingAppointments() {
        return appointmentRepository.findPendingAppointments();
    }
    
    public List<Appointment> getConfirmedAppointments() {
        return appointmentRepository.findConfirmedAppointments();
    }
    
    public List<Appointment> getCanceleldAppointments() {
        return appointmentRepository.findConfirmedAppointments();
    }
    
    public List<Appointment> getDoneAppointments() {
        return appointmentRepository.findDoneAppointments();
    }

    // Add other appointment-related methods as needed
    
    /**
     * Find appointments with multiple filters
     */
    public List<Appointment> findAppointmentsWithFilters(
            LocalDateTime startDate, 
            LocalDateTime endDate, 
            Long doctorId, 
            String status) {
        return appointmentRepository.findWithFilters(startDate, endDate, doctorId, status);
    }
    
    /**
     * Get upcoming appointments within a specified time period
     */
    public List<Appointment> getUpcomingAppointments(int daysInFuture) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime futureDate = now.plusDays(daysInFuture);
        return appointmentRepository.findUpcomingAppointments(now, futureDate);
    }
    
    /**
     * Get appointments for a specific month and year
     */
    public List<Appointment> getAppointmentsByMonth(int year, int month) {
        return appointmentRepository.findByMonthAndYear(month, year);
    }
    
    /**
     * Get appointments for today
     */
    public List<Appointment> getTodaysAppointments() {
        LocalDateTime startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1).minusSeconds(1);
        return appointmentRepository.findWithFilters(startOfDay, endOfDay, null, null);
    }
    
    /**
     * Get appointments for this week
     */
    public List<Appointment> getCurrentWeekAppointments() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.toLocalDate().atStartOfDay().minusDays(now.getDayOfWeek().getValue() - 1);
        LocalDateTime endOfWeek = startOfWeek.plusDays(7).minusSeconds(1);
        return appointmentRepository.findWithFilters(startOfWeek, endOfWeek, null, null);
    }
    
    /**
     * Get appointments for a specific doctor on a specific date
     */
    public List<Appointment> getDoctorAppointmentsByDate(Long doctorId, LocalDateTime date) {
        LocalDateTime startOfDay = date.toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1).minusSeconds(1);
        return appointmentRepository.findWithFilters(startOfDay, endOfDay, doctorId, null);
    }

 
    public List<Appointment> getAppointmentsForPatient(Long patientId) {
        return appointmentRepository.findByPatientPatientIdOrderByAppointmentDateDesc(patientId);
    }
}