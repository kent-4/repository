// Appointement-system/src/main/java/com/clinic/appointment_system/dto/CombinedPatientHistoryDTO.java
package com.clinic.appointment_system.dto;

import java.util.List;

public class CombinedPatientHistoryDTO {
    private List<PatientAppointmentHistoryDTO> consultationAppointments;
    private List<ServiceAppointmentHistoryDTO> serviceAppointments;

    public CombinedPatientHistoryDTO(List<PatientAppointmentHistoryDTO> consultationAppointments, List<ServiceAppointmentHistoryDTO> serviceAppointments) {
        this.consultationAppointments = consultationAppointments;
        this.serviceAppointments = serviceAppointments;
    }

    // Getters
    public List<PatientAppointmentHistoryDTO> getConsultationAppointments() { return consultationAppointments; }
    public List<ServiceAppointmentHistoryDTO> getServiceAppointments() { return serviceAppointments; }
}