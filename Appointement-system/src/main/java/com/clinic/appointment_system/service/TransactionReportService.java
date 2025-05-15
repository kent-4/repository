// Path: Appointement-system/src/main/java/com/clinic/appointment_system/service/TransactionReportService.java
package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Patient;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.PatientRepository;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TransactionReportService {

    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private ServiceAppointmentRepository serviceAppointmentRepository;
    @Autowired
    private EmailService emailService;

    // Removed: private final Map<String, String> pendingReportTokens = new ConcurrentHashMap<>();
    // Removed: requestReportConfirmation method

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a");

    /**
     * Fetches data, formats the report, and emails it directly to the user.
     * @param email The email address to send the report to.
     * @return true if the report was sent successfully, false otherwise.
     */
    public boolean generateAndSendTransactionReport(String email) {
        Patient patient = patientRepository.findByEmail(email);
        if (patient == null) {
            System.err.println("Patient not found for email: " + email);
            // You might want to throw a custom exception here or handle it differently
            // depending on how you want to inform the user in the controller.
            // For now, returning false indicates an issue.
            return false;
        }

        List<Appointment> doctorAppointments = appointmentRepository.findByPatientPatientIdOrderByAppointmentDateDesc(patient.getPatientId());
        List<ServiceAppointment> serviceAppointments = serviceAppointmentRepository.findByPatientPatientIdOrderByAppointmentDateDesc(patient.getPatientId());

        if (doctorAppointments.isEmpty() && serviceAppointments.isEmpty()) {
            System.out.println("No transactions found for patient ID: " + patient.getPatientId());
            // Send an email stating no transactions were found.
            String noTransactionSubject = "Your Clinic Transaction Report";
            String noTransactionText = "Dear " + patient.getFirstName() + ",\n\nNo transaction history was found for your account.\n\nThank you,\nYour Clinic";
            try {
                emailService.sendEmail(email, noTransactionSubject, noTransactionText);
                return true; // Successfully "sent" a report (even if it's a "no transactions" one)
            } catch (Exception e) {
                System.err.println("Failed to send 'no transaction' email to " + email + ": " + e.getMessage());
                return false;
            }
        }

        String reportContent = formatTransactionReport(patient, doctorAppointments, serviceAppointments);
        String subject = "Your Clinic Transaction Report";

        try {
            emailService.sendEmail(email, subject, reportContent);
            System.out.println("Transaction report sent successfully to: " + email);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to send transaction report to " + email + ": " + e.getMessage());
            return false;
        }
    }

    // formatTransactionReport method remains the same
    private String formatTransactionReport(Patient patient, List<Appointment> doctorAppointments, List<ServiceAppointment> serviceAppointments) {
        StringBuilder report = new StringBuilder();
        report.append("Dear ").append(patient.getFirstName()).append(",\n\n");
        report.append("Here is your transaction history with our clinic:\n\n");

        if (!doctorAppointments.isEmpty()) {
            report.append("--- Doctor Appointments ---\n");
            doctorAppointments.forEach(app -> {
                report.append("Date: ").append(app.getAppointmentDate() != null ? app.getAppointmentDate().format(FORMATTER) : "N/A").append("\n");
                report.append("Doctor: Dr. ").append(app.getDoctor() != null ? app.getDoctor().getLastName() : "N/A").append("\n");
                report.append("Reason: ").append(app.getReason()).append("\n");
                report.append("Status: ").append(app.getStatus()).append("\n");
                report.append("-------------------------\n");
            });
            report.append("\n");
        }

        if (!serviceAppointments.isEmpty()) {
            report.append("--- Service Bookings ---\n");
            serviceAppointments.forEach(sa -> {
                String serviceNames = sa.getServices().stream()
                                        .map(com.clinic.appointment_system.model.Service::getName)
                                        .collect(Collectors.joining(", "));
                report.append("Date: ").append(sa.getAppointmentDate() != null ? sa.getAppointmentDate().format(FORMATTER) : "N/A").append("\n");
                report.append("Service(s): ").append(serviceNames).append("\n");
                report.append("Status: ").append(sa.getStatus()).append("\n");
                report.append("----------------------\n");
            });
             report.append("\n");
        }

        report.append("Thank you for choosing our clinic.\n");
        return report.toString();
    }

    // Removed: processReportConfirmationAndSend method
}