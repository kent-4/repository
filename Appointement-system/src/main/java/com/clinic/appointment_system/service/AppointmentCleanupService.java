package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AppointmentCleanupService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentCleanupService.class);
    private static final String MISSED_STATUS = "Missed"; // Status for past PENDING appointments
    // No need for NO_SHOW_STATUS constant here, it's set manually

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private ServiceAppointmentRepository serviceAppointmentRepository;

    @Scheduled(cron = "0 0 1 * * ?") // Daily at 1 AM
    @Transactional
    public void updatePastPendingAppointmentsStatus() {
        LocalDateTime cutoffDateTime = LocalDateTime.now().with(LocalTime.MIDNIGHT);
        log.info("Running scheduled task: Updating status for PENDING appointments before {}", cutoffDateTime);

        List<String> pendingStatusList = List.of("Pending"); // ONLY target Pending

        // --- Update Doctor Appointments ---
        try {
            // Find only PENDING appointments before the cutoff
            List<Appointment> pastPendingDoctorAppointments = appointmentRepository.findAllByStatusInAndAppointmentDateBefore(
                    pendingStatusList, cutoffDateTime);

            if (!pastPendingDoctorAppointments.isEmpty()) {
                log.info("Found {} past PENDING doctor appointments to mark as '{}'.", pastPendingDoctorAppointments.size(), MISSED_STATUS);
                pastPendingDoctorAppointments.forEach(app -> {
                    log.debug("Updating PENDING doctor appointment ID {} to {}", app.getAppointmentId(), MISSED_STATUS);
                    app.setStatus(MISSED_STATUS);
                });
                appointmentRepository.saveAll(pastPendingDoctorAppointments);
                log.info("Successfully updated {} past PENDING doctor appointments.", pastPendingDoctorAppointments.size());
            } else {
                log.info("No past PENDING doctor appointments found requiring status update.");
            }
        } catch (Exception e) {
            log.error("Error updating past PENDING doctor appointments", e);
        }

        // --- Update Service Appointments ---
        try {
            // Find only PENDING service appointments before the cutoff
            List<ServiceAppointment> pastPendingServiceAppointments = serviceAppointmentRepository.findAllByStatusInAndAppointmentDateBefore(
                    pendingStatusList, cutoffDateTime);

            if (!pastPendingServiceAppointments.isEmpty()) {
                log.info("Found {} past PENDING service appointments to mark as '{}'.", pastPendingServiceAppointments.size(), MISSED_STATUS);
                pastPendingServiceAppointments.forEach(app -> {
                    log.debug("Updating PENDING service appointment ID {} to {}", app.getId(), MISSED_STATUS);
                    app.setStatus(MISSED_STATUS);
                });
                serviceAppointmentRepository.saveAll(pastPendingServiceAppointments);
                log.info("Successfully updated {} past PENDING service appointments.", pastPendingServiceAppointments.size());
            } else {
                log.info("No past PENDING service appointments found requiring status update.");
            }
        } catch (Exception e) {
            log.error("Error updating past PENDING service appointments", e);
        }

        log.info("Finished scheduled task for updating past PENDING appointments.");
    }
}