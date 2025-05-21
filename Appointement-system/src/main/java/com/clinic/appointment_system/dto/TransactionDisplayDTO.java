package com.clinic.appointment_system.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.ServiceAppointment;

public class TransactionDisplayDTO {
    private String transactionId;
    private LocalDateTime date;
    private String type;
    private String description;
    private String status;
    private Double amount;
    private String formattedAmount; // For display

    // Constructor for Doctor Appointment
    public TransactionDisplayDTO(Appointment appointment) {
        this.transactionId = "APPT-" + appointment.getAppointmentId();
        this.date = appointment.getAppointmentDate();
        this.type = "Doctor Consultation";
        this.description = "Consultation with Dr. " +
                           (appointment.getDoctor() != null ? appointment.getDoctor().getFirstName() + " " + appointment.getDoctor().getLastName() : "N/A") +
                           (appointment.getDoctor() != null && appointment.getDoctor().getSpecialization() != null ? " (" + appointment.getDoctor().getSpecialization() + ")" : "") +
                           (appointment.getReason() != null && !appointment.getReason().isEmpty() ? ". Reason: " + appointment.getReason() : "");
        this.status = appointment.getStatus();
        this.amount = appointment.getDoctor() != null ? appointment.getDoctor().getConsultationFee() : null;
        this.formattedAmount = formatAmount(this.amount);
    }

    // Constructor for Service Appointment
    public TransactionDisplayDTO(ServiceAppointment serviceAppointment) {
        this.transactionId = "SERV-" + serviceAppointment.getId();
        this.date = serviceAppointment.getAppointmentDate();
        this.type = "Medical Service";
        if (serviceAppointment.getServices() != null && !serviceAppointment.getServices().isEmpty()) {
            this.description = serviceAppointment.getServices().stream()
                                .map(service -> service.getName() + (service.getPriceserviceFee() != null ? " (₱" + String.format("%,.2f", service.getPriceserviceFee()) + ")" : ""))
                                .collect(Collectors.joining(", "));
            this.amount = serviceAppointment.getServices().stream()
                                .mapToDouble(service -> service.getPriceserviceFee() != null ? service.getPriceserviceFee() : 0.0)
                                .sum();
        } else {
            this.description = "N/A";
            this.amount = 0.0;
        }
        this.status = serviceAppointment.getStatus();
        this.formattedAmount = formatAmount(this.amount);
    }

    private String formatAmount(Double amount) {
        if (amount == null || amount == 0.0) return "-"; // Or "N/A" or "₱0.00" as you prefer
        return "₱" + String.format("%,.2f", amount);
    }

    // Getters
    public String getTransactionId() { return transactionId; }
    public LocalDateTime getDate() { return date; }
    public String getType() { return type; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public Double getAmount() { return amount; } // Keep raw amount if needed elsewhere
    public String getFormattedAmount() { return formattedAmount; } // Use this for display
}