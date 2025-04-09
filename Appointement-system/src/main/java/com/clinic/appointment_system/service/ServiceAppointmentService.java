package com.clinic.appointment_system.service;

import com.clinic.appointment_system.dto.ServiceAppointmentDTO;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ServiceAppointmentService {

    @Autowired
    private ServiceAppointmentRepository serviceAppointmentRepository;

    @Autowired
    private EmailService emailService;

    public List<ServiceAppointmentDTO> getAllServiceAppointments() {
        return serviceAppointmentRepository.findAllServiceAppointments();
    }
    
    public List<ServiceAppointmentDTO> getPendingServiceAppointments() {
        return serviceAppointmentRepository.findServiceAppointmentsByStatus("Pending");
    }

    public List<ServiceAppointmentDTO> getConfirmedServiceAppointments() {
        return serviceAppointmentRepository.findServiceAppointmentsByStatus("Confirmed");
    }

    public List<ServiceAppointmentDTO> getDoneServiceAppointments() {
        return serviceAppointmentRepository.findServiceAppointmentsByStatus("Done");
    }
    
    public List<ServiceAppointmentDTO> getAppointmentsByServiceId(Long serviceId) {
        return serviceAppointmentRepository.findAppointmentsByServiceId(serviceId);
    }
    
    public List<ServiceAppointmentDTO> getAppointmentsByServiceIdAndStatus(Long serviceId, String status) {
        if (serviceId != null && status != null) {
            return serviceAppointmentRepository.findServiceAppointmentsByServiceIdAndStatus(serviceId, status);
        } else if (serviceId != null) {
            return serviceAppointmentRepository.findAppointmentsByServiceId(serviceId);
        } else if (status != null) {
            return serviceAppointmentRepository.findServiceAppointmentsByStatus(status);
        } else {
            return serviceAppointmentRepository.findAllServiceAppointments();
        }
    }
    

    public ServiceAppointment createServiceAppointment(ServiceAppointment serviceAppointment) {
        ServiceAppointment createdAppointment = serviceAppointmentRepository.save(serviceAppointment);
        return createdAppointment;
    }

    public ServiceAppointment getServiceAppointmentById(Long id) {
        return serviceAppointmentRepository.findById(id).orElse(null);
    }

    public ServiceAppointment updateServiceAppointment(Long id, ServiceAppointment serviceAppointment) {
        serviceAppointment.setId(id);
        return serviceAppointmentRepository.save(serviceAppointment);
    }

    public void deleteServiceAppointment(Long id) {
        serviceAppointmentRepository.deleteById(id);
    }

    public ServiceAppointment confirmAppointment(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found"));
        appointment.setStatus("Confirmed");
        serviceAppointmentRepository.save(appointment);

        // Send confirmation email
        String subject = "Your Service Appointment is Confirmed";
        String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour service appointment on " +
                appointment.getAppointmentDate() + " is confirmed.";
        emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);

        return appointment;
    }

    public ServiceAppointment cancelAppointment(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found"));
        appointment.setStatus("Cancelled");
        serviceAppointmentRepository.save(appointment);

        // Send cancellation email
        String subject = "Your Service Appointment is Cancelled";
        String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour service appointment on " +
                appointment.getAppointmentDate() + " has been cancelled.";
        emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);

        return appointment;
    }

    public ServiceAppointment markAppointmentDone(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found"));
        appointment.setStatus("Done");
        serviceAppointmentRepository.save(appointment);

        // Send "done" email
        String subject = "Your Service Appointment is Completed";
        String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour service appointment on " +
                appointment.getAppointmentDate() + " is now completed.";
        emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);

        return appointment;
    }
    
}
