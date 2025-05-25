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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository appointmentRepository;
    
    @Autowired
    private ServiceRepository serviceRepository;
    
    @Autowired
    private EmailService emailService;

    public Appointment saveAppointment(Appointment appointment) {
        if (appointment.getAppointmentDate() == null) {
            throw new IllegalArgumentException("Appointment date is required.");
        }
        if (appointment.getAppointmentId() == null) {
            appointment.setCreatedAt(LocalDateTime.now());
        }
        return appointmentRepository.save(appointment);
    }
    
    @Transactional // Good practice for methods that modify data
    public Appointment confirmAppointment(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + id));
        
        if (!"Pending".equalsIgnoreCase(appointment.getStatus())) {
            System.err.println("Attempted to confirm a non-pending consultation: ID " + id + ", Status: " + appointment.getStatus());
            // Optionally throw an IllegalStateException or just return the appointment
            return appointment; 
        }

        appointment.setStatus("Confirmed");
        appointment.setConfirmedAt(LocalDateTime.now());
        Appointment confirmedAppointment = appointmentRepository.save(appointment);

        // Send confirmation email with fee information
        try {
            String subject = "Your Consultation Appointment is Confirmed";
            String patientName = confirmedAppointment.getPatient() != null ? confirmedAppointment.getPatient().getFirstName() : "Patient";
            String doctorName = confirmedAppointment.getDoctor() != null ? "Dr. " + confirmedAppointment.getDoctor().getLastName() : "the doctor";
            String appointmentTime = confirmedAppointment.getAppointmentDate().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a"));
            
            StringBuilder emailText = new StringBuilder();
            emailText.append("Dear ").append(patientName).append(",\n\n");
            emailText.append("Your consultation appointment with ").append(doctorName);
            emailText.append(" on ").append(appointmentTime).append(" is confirmed.\n\n");
            
            Double consultationFee = (confirmedAppointment.getDoctor() != null && confirmedAppointment.getDoctor().getConsultationFee() != null) 
                                     ? confirmedAppointment.getDoctor().getConsultationFee() 
                                     : null;

            if (consultationFee != null && consultationFee > 0) {
                emailText.append("Consultation Fee: PHP ").append(String.format("%,.2f", consultationFee)).append(".\n");
                emailText.append("Please be prepared to settle this amount at the clinic.\n\n");
            } else {
                emailText.append("Please inquire at the clinic regarding any applicable fees.\n\n");
            }
            
            emailText.append("Reason for visit: ").append(confirmedAppointment.getReason()).append("\n\n");
            emailText.append("Thank you for choosing Our Clinic.");

            if (confirmedAppointment.getPatient() != null && confirmedAppointment.getPatient().getEmail() != null) {
                emailService.sendEmail(confirmedAppointment.getPatient().getEmail(), subject, emailText.toString());
            } else {
                System.err.println("Cannot send confirmation email: Patient or patient email is null for appointment ID " + id);
            }
        } catch (Exception e) {
             System.err.println("Failed to send confirmation email for consultation appointment " + id + ": " + e.getMessage());
             // Don't throw error here to ensure the appointment confirmation itself is not rolled back, but log the email failure.
        }
        return confirmedAppointment;
    }
    
    @Transactional
    public Appointment reconfirmMissedAppointment(Long appointmentId, LocalDateTime newAppointmentDate, String newReason) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));

        if (!"Missed".equalsIgnoreCase(appointment.getStatus()) && !"No Show".equalsIgnoreCase(appointment.getStatus())) {
            throw new IllegalStateException("Only 'Missed' or 'No Show' appointments can be reconfirmed. Current status: " + appointment.getStatus());
        }

        if (newAppointmentDate == null) {
            throw new IllegalArgumentException("A new appointment date is required to reconfirm.");
        }

        // Ensure the new date is not in the past (relative to the current moment of reconfirming)
        if (newAppointmentDate.isBefore(LocalDateTime.now())) {
            // Allow reconfirming for today even if time has slightly passed, but not for a clearly past date/time.
            // Adjust this leniency as needed. For simplicity, let's ensure it's at least today.
            if (newAppointmentDate.toLocalDate().isBefore(LocalDate.now())) {
                throw new IllegalStateException("The new appointment date must be in the present or future.");
            }
        }

        appointment.setStatus("Confirmed");
        appointment.setAppointmentDate(newAppointmentDate); // Update to the new date/time
        if (newReason != null && !newReason.trim().isEmpty()) {
            appointment.setReason(newReason.trim()); // Optionally update reason
        }
        appointment.setConfirmedAt(LocalDateTime.now()); // Set new confirmation time
        // Clear previous completion/cancellation/findings if necessary
        appointment.setCompletedAt(null);
        appointment.setCancelledAt(null);
        // Decide if doctorFindings should be cleared or kept. For a reconfirmed appt, usually clear.
        // appointment.setDoctorFindings(null); // Uncomment if findings should be cleared

        Appointment reconfirmedAppointment = appointmentRepository.save(appointment);

        // Send a notification email for the rescheduled/reconfirmed appointment
        try {
            String subject = "Your Appointment has been Rescheduled and Confirmed";
            String patientName = reconfirmedAppointment.getPatient() != null ? reconfirmedAppointment.getPatient().getFirstName() : "Patient";
            String doctorName = reconfirmedAppointment.getDoctor() != null ? "Dr. " + reconfirmedAppointment.getDoctor().getLastName() : "the doctor";
            String appointmentTime = reconfirmedAppointment.getAppointmentDate().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a"));

            StringBuilder emailText = new StringBuilder();
            emailText.append("Dear ").append(patientName).append(",\n\n");
            emailText.append("Your appointment with ").append(doctorName);
            emailText.append(" has been rescheduled and is now confirmed for: ").append(appointmentTime).append(".\n\n");
            emailText.append("Reason for visit: ").append(reconfirmedAppointment.getReason()).append("\n\n");
            emailText.append("Thank you,\nOur Clinic");

            if (reconfirmedAppointment.getPatient() != null && reconfirmedAppointment.getPatient().getEmail() != null) {
                emailService.sendEmail(reconfirmedAppointment.getPatient().getEmail(), subject, emailText.toString());
            }
        } catch (Exception e) {
             System.err.println("Failed to send reconfirmation email for appointment " + appointmentId + ": " + e.getMessage());
        }

        return reconfirmedAppointment;
    }
    
    @Transactional
    public Appointment markAppointmentDone(Long id) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(id);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();

            if (!"Confirmed".equalsIgnoreCase(appointment.getStatus())) {
                throw new IllegalStateException("Only 'Confirmed' appointments can be marked as 'Done'. Current status: " + appointment.getStatus());
            }

            // New Logic: Allow marking as 'Done' if appointment date is today or in the past.
            // Disallow for future appointments.
            if (appointment.getAppointmentDate().toLocalDate().isAfter(LocalDate.now())) {
                throw new IllegalStateException("Cannot mark a future appointment as 'Done'. Appointment date: " +
                        appointment.getAppointmentDate().toLocalDate() + ", Current date: " + LocalDate.now());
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
             if (appointment.getAppointmentDate().isAfter(LocalDateTime.now())) {
                 throw new IllegalStateException("Cannot mark a future appointment as No Show.");
            }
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