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
}