package com.clinic.appointment_system.service;

import com.clinic.appointment_system.dto.TransactionDisplayDTO; // Import the new DTO
import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Patient;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.PatientRepository;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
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

    // Formatter for dates within the HTML email
    private static final DateTimeFormatter HTML_DATE_FORMATTER = DateTimeFormatter.ofPattern("MMMM dd, yyyy 'at' hh:mm a");

    // This method can be used if you also want to display this data on a webpage.
    // For now, it's used by generateAndSendTransactionReport to prepare data for the HTML email.
    public List<TransactionDisplayDTO> getStructuredTransactionHistory(Patient patient) {
        List<TransactionDisplayDTO> transactions = new ArrayList<>();

        List<Appointment> doctorAppointments = appointmentRepository.findByPatientPatientIdOrderByAppointmentDateDesc(patient.getPatientId());
        doctorAppointments.forEach(app -> transactions.add(new TransactionDisplayDTO(app)));

        List<ServiceAppointment> serviceAppointments = serviceAppointmentRepository.findByPatientPatientIdOrderByAppointmentDateDesc(patient.getPatientId());
        serviceAppointments.forEach(sa -> transactions.add(new TransactionDisplayDTO(sa)));

        transactions.sort(Comparator.comparing(TransactionDisplayDTO::getDate, Comparator.nullsLast(Comparator.reverseOrder())));
        return transactions;
    }

    public boolean generateAndSendTransactionReport(String email) {
        Patient patient = patientRepository.findByEmail(email);
        if (patient == null) {
            System.err.println("Patient not found for email: " + email);
            return false; // Or throw specific exception
        }

        List<TransactionDisplayDTO> transactions = getStructuredTransactionHistory(patient);
        String subject = "Your Clinic Transaction Report";
        String htmlEmailContent = buildHtmlTransactionReport(patient, transactions);

        try {
            emailService.sendHtmlEmail(email, subject, htmlEmailContent);
            System.out.println("HTML Transaction report sent successfully to: " + email);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to send HTML transaction report to " + email + ": " + e.getMessage());
            return false;
        }
    }

    private String buildHtmlTransactionReport(Patient patient, List<TransactionDisplayDTO> transactions) {
        StringBuilder html = new StringBuilder();

        // Basic Styling (inline for better email client compatibility where possible, or use <style> for broader rules)
        html.append("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>")
            .append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>")
            .append("<title>Your Transaction History</title>")
            .append("<style>")
            .append("body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 0; background-color: #f4f7f9; }")
            .append(".email-container { width: 100%; max-width: 680px; margin: 20px auto; background-color: #ffffff; padding: 25px; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.05); }")
            .append(".header { text-align: center; padding-bottom: 15px; border-bottom: 1px solid #e0e5eb; margin-bottom: 25px; }")
            .append(".header h1 { font-size: 24px; color: #005A9C; margin-bottom: 5px; }") // Clinic primary color for header
            .append(".transaction-table { width: 100%; border-collapse: collapse; margin-top: 20px; font-size: 14px; }")
            .append(".transaction-table th, .transaction-table td { border: 1px solid #e0e5eb; padding: 10px; text-align: left; }")
            .append(".transaction-table th { background-color: #f0f4f7; font-weight: 600; }")
            .append(".transaction-table tr:nth-child(even) { background-color: #f9fafb; }")
            .append(".status-badge { padding: 3px 8px; border-radius: 12px; font-size: 0.8em; font-weight: 500; color: white; }")
            .append(".status-pending { background-color: #ffc107; color: #333; }") // Bootstrap warning-like
            .append(".status-confirmed { background-color: #0d6efd; }") // Bootstrap primary-like
            .append(".status-done, .status-completed { background-color: #198754; }")       // Bootstrap success-like
            .append(".status-cancelled, .status-rejected { background-color: #dc3545; }")    // Bootstrap danger-like
            .append(".status-missed, .status-no-show { background-color: #6c757d; }") // Bootstrap secondary-like
            .append(".footer { text-align: center; margin-top: 30px; padding-top: 15px; border-top: 1px solid #e0e5eb; font-size: 12px; color: #777; }")
            .append("</style></head><body>")
            .append("<div class='email-container'>")
            .append("<div class='header'><h1>Our Clinic</h1><p>Transaction History</p></div>")
            .append("<p>Dear ").append(patient.getFirstName()).append(" ").append(patient.getLastName()).append(",</p>")
            .append("<p>Thank you for your trust in Our Clinic. Please find your transaction history below:</p>");

        if (transactions.isEmpty()) {
            html.append("<p style='text-align:center; color:#555;'>No transactions found for your account.</p>");
        } else {
            html.append("<table class='transaction-table'>")
                .append("<thead><tr><th>Date & Time</th><th>Type</th><th>Description</th><th>Fee</th><th>Status</th><th>Reference ID</th></tr></thead>")
                .append("<tbody>");

            for (TransactionDisplayDTO tx : transactions) {
                String statusClass = tx.getStatus() != null ? "status-" + tx.getStatus().toLowerCase().replace(" ", "-") : "status-unknown";
                html.append("<tr>")
                    .append("<td>").append(tx.getDate() != null ? tx.getDate().format(HTML_DATE_FORMATTER) : "N/A").append("</td>")
                    .append("<td>").append(tx.getType() != null ? tx.getType() : "-").append("</td>")
                    .append("<td>").append(tx.getDescription() != null ? tx.getDescription() : "-").append("</td>")
                    .append("<td>").append(tx.getFormattedAmount()).append("</td>")
                    .append("<td><span class='status-badge ").append(statusClass).append("'>")
                    .append(tx.getStatus() != null ? tx.getStatus() : "-").append("</span></td>")
                    .append("<td>").append(tx.getTransactionId() != null ? tx.getTransactionId() : "-").append("</td>")
                    .append("</tr>");
            }
            html.append("</tbody></table>");
        }

        html.append("<div class='footer'>")
            .append("<p>If you have any questions regarding this report, please contact us at [Your Clinic Phone Number] or reply to this email.</p>")
            .append("<p>&copy; ").append(java.time.Year.now().getValue()).append(" Our Clinic. All rights reserved.<br/>")
            .append("[Your Clinic Address Line 1]<br/>[Your Clinic Address Line 2 (Optional)]</p>")
            .append("</div>")
            .append("</div></body></html>");

        return html.toString();
    }

    // This plain text formatter is no longer directly called by generateAndSendTransactionReport for HTML emails.
    // You can keep it for other uses or remove it if all emails are HTML.
    // For now, let's assume it might be needed elsewhere or can be removed later.
    private String formatTransactionReportForEmail(Patient patient, List<Appointment> doctorAppointments, List<ServiceAppointment> serviceAppointments) {
        // ... (This method remains as it was in your provided code, or can be removed/simplified)
        // For this Option 2, its direct output is not used by the primary email sending logic.
        // I'll keep its previous structure for reference.
        StringBuilder report = new StringBuilder();
        report.append("Dear ").append(patient.getFirstName()).append(",\n\n");
        if (patient.getAge() != null) { // Use the getAge() method from Patient entity
            report.append(" (Age: ").append(patient.getAge()).append(")");
        }
        report.append("Here is your transaction history with our clinic:\n\n");

        if (!doctorAppointments.isEmpty()) {
            report.append("--- Doctor Appointments ---\n");
            doctorAppointments.forEach(app -> {
                report.append("Date: ").append(app.getAppointmentDate() != null ? app.getAppointmentDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")) : "N/A").append("\n");
                report.append("Doctor: Dr. ").append(app.getDoctor() != null ? app.getDoctor().getLastName() : "N/A").append("\n");
                report.append("Reason: ").append(app.getReason()).append("\n");
                report.append("Status: ").append(app.getStatus()).append("\n");
                Double fee = app.getDoctor() != null ? app.getDoctor().getConsultationFee() : null;
                if (fee != null) {
                    report.append("Fee: ₱").append(String.format("%,.2f", fee)).append("\n");
                }
                report.append("-------------------------\n");
            });
            report.append("\n");
        }

        if (!serviceAppointments.isEmpty()) {
            report.append("--- Service Bookings ---\n");
            serviceAppointments.forEach(sa -> {
                String serviceNames = sa.getServices().stream()
                                        .map(s -> s.getName() + (s.getPriceserviceFee() != null ? " (₱" + String.format("%,.2f", s.getPriceserviceFee()) + ")" : ""))
                                        .collect(Collectors.joining(", "));
                Double totalFee = sa.getServices().stream()
                                    .mapToDouble(s -> s.getPriceserviceFee() != null ? s.getPriceserviceFee() : 0.0)
                                    .sum();
                report.append("Date: ").append(sa.getAppointmentDate() != null ? sa.getAppointmentDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")) : "N/A").append("\n");
                report.append("Service(s): ").append(serviceNames).append("\n");
                if (totalFee > 0) {
                    report.append("Total Fee: ₱").append(String.format("%,.2f", totalFee)).append("\n");
                }
                report.append("Status: ").append(sa.getStatus()).append("\n");
                report.append("----------------------\n");
            });
             report.append("\n");
        }

        report.append("Thank you for choosing our clinic.\n");
        return report.toString();
    }
}