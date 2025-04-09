package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.repository.AppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository appointmentRepository;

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
            appointment.setStatus("Done");
            appointment.setCompletedAt(LocalDateTime.now());
            return appointmentRepository.save(appointment);
        }
        throw new IllegalArgumentException("Appointment not found with ID: " + id);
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
}