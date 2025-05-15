package com.clinic.appointment_system.service;

import com.clinic.appointment_system.dto.AvailableServiceSlotDTO;
import com.clinic.appointment_system.dto.ServiceAppointmentDTO;
import com.clinic.appointment_system.model.ClinicSettings;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator; // Import Comparator
import java.util.List;
import java.util.stream.Collectors; // Import Collectors
import java.util.stream.Stream; // Import Stream

@Service
public class ServiceAppointmentService {

    @Autowired
    private ServiceAppointmentRepository serviceAppointmentRepository;

    @Autowired
    private EmailService emailService;
    
    @Autowired
    private ClinicSettingsService clinicSettingsService; // Inject ClinicSettingsService
    
    public static final int MAX_CONCURRENT_SERVICES_PER_SLOT = 3; // Example: Clinic can handle 3 services concurrently per slot
    public static final int SERVICE_SLOT_DURATION_HOURS = 1; // Assuming 1-hour slots for services

    // ... existing methods ...

    public List<ServiceAppointmentDTO> getAllServiceAppointments() {
        return serviceAppointmentRepository.findAllServiceAppointments();
    }

    public List<ServiceAppointmentDTO> getPendingServiceAppointments() {
        return serviceAppointmentRepository.findServiceAppointmentsByStatus("Pending");
    }

    public List<ServiceAppointmentDTO> getConfirmedServiceAppointments() {
        return serviceAppointmentRepository.findServiceAppointmentsByStatus("Confirmed");
    }

     public List<ServiceAppointmentDTO> getCancelledServiceAppointments() { // Added Cancelled
        return serviceAppointmentRepository.findServiceAppointmentsByStatus("Cancelled");
    }

    public List<ServiceAppointmentDTO> getDoneServiceAppointments() {
        return serviceAppointmentRepository.findServiceAppointmentsByStatus("Done");
    }

    public List<ServiceAppointmentDTO> getAppointmentsByServiceId(Long serviceId) {
        return serviceAppointmentRepository.findAppointmentsByServiceId(serviceId);
    }
    
    
    public List<AvailableServiceSlotDTO> getAvailableServiceSlotsByDate(LocalDate date) {
        List<AvailableServiceSlotDTO> availableSlots = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        DayOfWeek dayOfWeek = date.getDayOfWeek();

        ClinicSettings clinicHours = clinicSettingsService.getClinicHoursForDay(dayOfWeek);

        if (clinicHours == null || clinicHours.getOpeningTime() == null || clinicHours.getClosingTime() == null) {
            return availableSlots; 
        }

        LocalTime slotPointer = clinicHours.getOpeningTime();
        LocalTime clinicCloseTime = clinicHours.getClosingTime();

        while (slotPointer.isBefore(clinicCloseTime)) {
            LocalDateTime slotStartDateTime = date.atTime(slotPointer);
            LocalDateTime slotEndDateTime = slotStartDateTime.plusHours(SERVICE_SLOT_DURATION_HOURS);

            if (slotEndDateTime.toLocalTime().isAfter(clinicCloseTime) && !slotEndDateTime.toLocalTime().equals(clinicCloseTime) ) {
                 if(clinicCloseTime.equals(date.atTime(clinicCloseTime).toLocalTime())){ 
                    slotEndDateTime = date.atTime(clinicCloseTime);
                 } else {
                    break; 
                 }
            }
             if (slotStartDateTime.isEqual(slotEndDateTime)) break; 

            if (slotStartDateTime.isAfter(now)) {
                long currentBookingsForSlot = serviceAppointmentRepository.countActiveServicesForSlot(slotStartDateTime);
                if (currentBookingsForSlot < MAX_CONCURRENT_SERVICES_PER_SLOT) {
                    int remainingCapacity = MAX_CONCURRENT_SERVICES_PER_SLOT - (int) currentBookingsForSlot; // Calculate remaining capacity
                    AvailableServiceSlotDTO slotDTO = new AvailableServiceSlotDTO(slotStartDateTime, slotEndDateTime, remainingCapacity); // Pass to DTO
                    availableSlots.add(slotDTO);
                }
            }
            slotPointer = slotPointer.plusHours(SERVICE_SLOT_DURATION_HOURS);
        }
        return availableSlots;
    }


    // Method used by old (potentially removed) controller logic
    public List<ServiceAppointmentDTO> getAppointmentsByServiceIdAndStatus(Long serviceId, String status) {
        if (serviceId != null && status != null && !status.isEmpty()) {
            return serviceAppointmentRepository.findServiceAppointmentsByServiceIdAndStatus(serviceId, status);
        } else if (serviceId != null) {
            return serviceAppointmentRepository.findAppointmentsByServiceId(serviceId);
        } else if (status != null && !status.isEmpty()) {
            return serviceAppointmentRepository.findServiceAppointmentsByStatus(status);
        } else {
            return serviceAppointmentRepository.findAllServiceAppointments();
        }
    }


    public ServiceAppointment createServiceAppointment(ServiceAppointment serviceAppointment) {
        ServiceAppointment createdAppointment = serviceAppointmentRepository.save(serviceAppointment);
        // Consider sending email upon creation as well?
        return createdAppointment;
    }

    public ServiceAppointment getServiceAppointmentById(Long id) {
        // Prefer findById for Optional handling
        return serviceAppointmentRepository.findById(id).orElse(null);
    }

    public ServiceAppointment updateServiceAppointment(Long id, ServiceAppointment serviceAppointment) {
        // It's safer to fetch the existing one first, update fields, then save
        ServiceAppointment existing = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found for update: " + id));
        // Update necessary fields from serviceAppointment -> existing
        // e.g., existing.setStatus(serviceAppointment.getStatus()); ...
        existing.setStatus(serviceAppointment.getStatus()); // Example update
        existing.setAppointmentDate(serviceAppointment.getAppointmentDate()); // Example update
        // Add other fields as needed
        return serviceAppointmentRepository.save(existing);
        // Original code: (less safe, could overwrite unintended fields or create new if ID mismatch)
        // serviceAppointment.setId(id);
        // return serviceAppointmentRepository.save(serviceAppointment);
    }

    public void deleteServiceAppointment(Long id) {
         if (!serviceAppointmentRepository.existsById(id)) {
             throw new RuntimeException("Service Appointment not found for deletion: " + id);
         }
        serviceAppointmentRepository.deleteById(id);
    }

    // --- Status Change Methods with Email ---

    public ServiceAppointment confirmAppointment(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found: " + id));
        if (!"Pending".equalsIgnoreCase(appointment.getStatus())) {
            System.err.println("Attempted to confirm a non-pending service appointment: ID " + id + ", Status: " + appointment.getStatus());
            // Optional: throw exception or just return the appointment as is
            // throw new IllegalStateException("Only Pending appointments can be confirmed.");
             return appointment; // Or return null/throw exception
        }
        appointment.setStatus("Confirmed");
        serviceAppointmentRepository.save(appointment);

        // Send confirmation email
        try {
            String subject = "Your Service Appointment is Confirmed";
            String serviceNames = appointment.getServices().stream().map(com.clinic.appointment_system.model.Service::getName).collect(Collectors.joining(", "));
            String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour service appointment for " + serviceNames + " on " +
                    appointment.getAppointmentDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' HH:mm")) + " is confirmed.";
            emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);
        } catch (Exception e) {
             System.err.println("Failed to send confirmation email for service appointment " + id + ": " + e.getMessage());
             // Don't throw error here, booking is confirmed, but log failure
        }
        return appointment;
    }

    public ServiceAppointment cancelAppointment(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found: " + id));
        if ("Done".equalsIgnoreCase(appointment.getStatus()) || "Cancelled".equalsIgnoreCase(appointment.getStatus())) {
             System.err.println("Attempted to cancel an already completed or cancelled service appointment: ID " + id);
            // return appointment; // Or throw exception
             throw new IllegalStateException("Cannot cancel an appointment that is already Done or Cancelled.");
        }
        appointment.setStatus("Cancelled");
        // appointment.setCancelledAt(LocalDateTime.now()); // Assuming you add this field to ServiceAppointment model
        serviceAppointmentRepository.save(appointment);

        // Send cancellation email
        try {
            String subject = "Your Service Appointment is Cancelled";
             String serviceNames = appointment.getServices().stream().map(com.clinic.appointment_system.model.Service::getName).collect(Collectors.joining(", "));
             String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour service appointment for " + serviceNames + " on " +
                    appointment.getAppointmentDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' HH:mm")) + " has been cancelled.";
             emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);
         } catch (Exception e) {
              System.err.println("Failed to send cancellation email for service appointment " + id + ": " + e.getMessage());
         }
        return appointment;
    }

    public ServiceAppointment markAppointmentDone(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found: " + id));
        if (!"Confirmed".equalsIgnoreCase(appointment.getStatus())) {
            System.err.println("Attempted to mark a non-confirmed service appointment as done: ID " + id + ", Status: " + appointment.getStatus());
            // throw new IllegalStateException("Only Confirmed appointments can be marked as Done.");
             return appointment; // Or throw exception
        }
        appointment.setStatus("Done");
        // appointment.setCompletedAt(LocalDateTime.now()); // Assuming you add this field
        serviceAppointmentRepository.save(appointment);

        // Send "done" email
        try {
            String subject = "Your Service Appointment is Completed";
             String serviceNames = appointment.getServices().stream().map(com.clinic.appointment_system.model.Service::getName).collect(Collectors.joining(", "));
             String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour service appointment for " + serviceNames + " on " +
                    appointment.getAppointmentDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' HH:mm")) + " is now completed.";
             emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);
         } catch (Exception e) {
              System.err.println("Failed to send completion email for service appointment " + id + ": " + e.getMessage());
         }
        return appointment;
    }

    // --- Implementation for findFilteredAndSorted ---
    public List<ServiceAppointmentDTO> findFilteredAndSorted(Long serviceId, String status, String sort) {
        // 1. Fetch baseline data (already DTOs)
        List<ServiceAppointmentDTO> appointments;
        // Use more specific queries if possible, otherwise fetch all and filter
        // This is inefficient for large datasets but works for now.
        // A better approach uses Specifications or Querydsl in the repository.
        appointments = serviceAppointmentRepository.findAllServiceAppointments();

        // 2. Apply Filtering
        Stream<ServiceAppointmentDTO> stream = appointments.stream();

        if (serviceId != null) {
            stream = stream.filter(dto -> dto.getServiceId() != null && dto.getServiceId().equals(serviceId));
        }
        if (status != null && !status.isEmpty()) {
            stream = stream.filter(dto -> status.equalsIgnoreCase(dto.getStatus()));
        }

        // 3. Apply Sorting
        Comparator<ServiceAppointmentDTO> comparator;
        if ("oldest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.naturalOrder()));
        } else { // Default to newest
            comparator = Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        stream = stream.sorted(comparator);

        // 4. Collect results
        return stream.collect(Collectors.toList());
    }
    
    @Transactional // Add if not present
    public ServiceAppointment markAppointmentNoShow(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found: " + id));

        // Allow marking Confirmed appointments as No Show
        if (!"Confirmed".equalsIgnoreCase(appointment.getStatus())) {
             throw new IllegalStateException("Only Confirmed service appointments can be marked as No Show. Current status: " + appointment.getStatus());
        }
         // Optional: Add check if appointment date is actually in the past
        // if (appointment.getAppointmentDate().isAfter(LocalDateTime.now())) {
        //    throw new IllegalStateException("Cannot mark a future service appointment as No Show.");
        // }

        appointment.setStatus("No Show");
         // Optional: Add a specific timestamp field if needed
        serviceAppointmentRepository.save(appointment);

        // No email typically needed for No Show
        return appointment;
    }

}