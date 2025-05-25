package com.clinic.appointment_system.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator; // Import Comparator
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors; // Import Collectors
import java.util.stream.Stream; // Import Stream

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.clinic.appointment_system.dto.AvailableServiceSlotDTO;
import com.clinic.appointment_system.dto.ParameterInputDTO;
import com.clinic.appointment_system.dto.ServiceAppointmentDTO;
import com.clinic.appointment_system.dto.ServiceResultInputDTO;
import com.clinic.appointment_system.model.ClinicSettings;
import com.clinic.appointment_system.model.ResultInterpretationFlag;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.model.ServiceResult;
import com.clinic.appointment_system.model.ServiceResultParameter;
import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import com.clinic.appointment_system.repository.ServiceResultRepository;
import com.clinic.appointment_system.repository.StaffRepository;
import com.clinic.appointment_system.repository.UserRepository;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;

@Service
public class ServiceAppointmentService {

    @Autowired
    private ServiceAppointmentRepository serviceAppointmentRepository;

    @Autowired
    private EmailService emailService;
    
    @Autowired
    private ClinicSettingsService clinicSettingsService; // Inject ClinicSettingsService
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private StaffRepository staffRepository;
    
    @Autowired 
    private ServiceResultRepository serviceResultRepository;
    
    public static final int MAX_CONCURRENT_SERVICES_PER_SLOT = 3; // Example: Clinic can handle 3 services concurrently per slot
    public static final int SERVICE_SLOT_DURATION_HOURS = 1; // Assuming 1-hour slots for services

    

    public List<ServiceAppointmentDTO> getAppointmentsByServiceIdAndStatus(Long serviceId, String status) {
        List<ServiceAppointment> entities = serviceAppointmentRepository.findServiceAppointmentEntitiesByServiceIdAndStatus(serviceId, status);
        return entities.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    public List<ServiceAppointmentDTO> getAppointmentsByServiceId(Long serviceId) {
        List<ServiceAppointment> entities = serviceAppointmentRepository.findServiceAppointmentEntitiesByServiceId(serviceId);
        return entities.stream().map(this::mapToDTO).collect(Collectors.toList());
    }
    
    public List<ServiceAppointmentDTO> getServiceAppointmentsByStatus(String status) {
        List<ServiceAppointment> entities = serviceAppointmentRepository.findServiceAppointmentEntitiesByStatus(status);
         return entities.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    // This method in your service was already good if mapToDTO is correct
    // but the repository method it calls has been changed.
    public List<ServiceAppointmentDTO> getAllServiceAppointments() {
        List<ServiceAppointment> entities = serviceAppointmentRepository.findAllServiceAppointmentEntitiesWithDetails();
        return entities.stream()
                .map(this::mapToDTO)
                .sorted(Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.reverseOrder()))) 
                .collect(Collectors.toList());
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

    @Transactional // Good practice for methods that modify data
    public ServiceAppointment confirmAppointment(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Service Appointment not found: " + id));
        
        if (!"Pending".equalsIgnoreCase(appointment.getStatus())) {
            System.err.println("Attempted to confirm a non-pending service appointment: ID " + id + ", Status: " + appointment.getStatus());
            return appointment; 
        }
        appointment.setStatus("Confirmed");
        ServiceAppointment confirmedAppointment = serviceAppointmentRepository.save(appointment);

        // Send confirmation email with fee information
        try {
            String subject = "Your Service Appointment is Confirmed";
            String patientName = confirmedAppointment.getPatient() != null ? confirmedAppointment.getPatient().getFirstName() : "Patient";
            String serviceNames = "N/A";
            double totalServiceFee = 0.0;

            if (confirmedAppointment.getServices() != null && !confirmedAppointment.getServices().isEmpty()) {
                serviceNames = confirmedAppointment.getServices().stream()
                                  .map(com.clinic.appointment_system.model.Service::getName)
                                  .collect(Collectors.joining(", "));
                totalServiceFee = confirmedAppointment.getServices().stream()
                                   .mapToDouble(s -> s.getPriceserviceFee() != null ? s.getPriceserviceFee() : 0.0)
                                   .sum();
            }
            
            String appointmentTime = confirmedAppointment.getAppointmentDate().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a"));

            StringBuilder emailText = new StringBuilder();
            emailText.append("Dear ").append(patientName).append(",\n\n");
            emailText.append("Your service appointment for: ").append(serviceNames).append("\n");
            emailText.append("Scheduled on: ").append(appointmentTime).append(" is confirmed.\n\n");

            if (totalServiceFee > 0) {
                emailText.append("Total Service Fee: PHP ").append(String.format("%,.2f", totalServiceFee)).append(".\n");
                emailText.append("Please be prepared to settle this amount at the clinic.\n\n");
            } else {
                emailText.append("Please inquire at the clinic regarding any applicable fees.\n\n");
            }
            
            emailText.append("Thank you for choosing Our Clinic.");
            
            if (confirmedAppointment.getPatient() != null && confirmedAppointment.getPatient().getEmail() != null) {
                emailService.sendEmail(confirmedAppointment.getPatient().getEmail(), subject, emailText.toString());
            } else {
                 System.err.println("Cannot send confirmation email: Patient or patient email is null for service appointment ID " + id);
            }
        } catch (Exception e) {
             System.err.println("Failed to send confirmation email for service appointment " + id + ": " + e.getMessage());
        }
        return confirmedAppointment;
    }

    @Transactional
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

    @Transactional
    public ServiceAppointment markAppointmentDone(Long id) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found: " + id));
        if (!"Confirmed".equalsIgnoreCase(appointment.getStatus())) {
            System.err.println("Attempted to mark a non-confirmed service appointment as done: ID " + id + ", Status: " + appointment.getStatus());
            throw new IllegalStateException("Only Confirmed service appointments can be marked as Done.");
        }

        // New logic: Check if the appointment date is today
        if (!appointment.getAppointmentDate().toLocalDate().equals(LocalDate.now())) {
            throw new IllegalStateException("Service appointments can only be marked as 'Done' on the day of the appointment. Appointment date: " + appointment.getAppointmentDate().toLocalDate() + ", Current date: " + LocalDate.now());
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
        List<ServiceAppointment> entities;
        // This is a simplified fetch. Ideally, use Specifications or Querydsl for DB-level filtering.
        entities = serviceAppointmentRepository.findAll(); 

        Stream<ServiceAppointment> stream = entities.stream();

        if (serviceId != null) {
            stream = stream.filter(sa -> sa.getServices().stream().anyMatch(s -> s.getId().equals(serviceId)));
        }
        if (status != null && !status.isEmpty()) {
            stream = stream.filter(sa -> status.equalsIgnoreCase(sa.getStatus()));
        }
        
        // Map to DTO *after* filtering entities as much as possible
        List<ServiceAppointmentDTO> dtos = stream.map(this::mapToDTO).collect(Collectors.toList());

        // Sort DTOs
        Comparator<ServiceAppointmentDTO> comparator;
        if ("oldest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.naturalOrder()));
        } else { // Default to newest
            comparator = Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        dtos.sort(comparator);

        return dtos;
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
    
    private ServiceAppointmentDTO mapToDTO(ServiceAppointment sa) {
        String concatenatedServiceNames = "N/A";
        Long primaryServiceId = null;
        if (sa.getServices() != null && !sa.getServices().isEmpty()) {
            concatenatedServiceNames = sa.getServices().stream()
                                         .map(com.clinic.appointment_system.model.Service::getName)
                                         .collect(Collectors.joining(", "));
            primaryServiceId = sa.getServices().get(0).getId();
        }

        boolean hasResults = sa.getResult() != null && // Check if ServiceResult object exists
                             ( (sa.getResult().getOverallSummaryOrInterpretation() != null && !sa.getResult().getOverallSummaryOrInterpretation().trim().isEmpty()) ||
                               (sa.getResult().getParameters() != null && !sa.getResult().getParameters().isEmpty()) );


        return new ServiceAppointmentDTO(
            sa.getId(),
            sa.getPatient() != null ? sa.getPatient().getFirstName() : "",
            sa.getPatient() != null ? sa.getPatient().getLastName() : "",
            sa.getPatient() != null ? sa.getPatient().getEmail() : "",
            concatenatedServiceNames,
            primaryServiceId,
            sa.getAppointmentDate(),
            sa.getStatus(),
            sa.getAssignedStaff(), // Pass the User object
            hasResults
        );
    }
    
    // Modified to map entities to DTOs here for better control
    public List<ServiceAppointmentDTO> getAllServiceAppointmentsPopulated() {
        return serviceAppointmentRepository.findAll().stream()
                .map(this::mapToDTO)
                .sorted(Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.reverseOrder()))) // Example sort
                .collect(Collectors.toList());
    }
    
    public List<ServiceAppointmentDTO> getServiceAppointmentsForStaff(Long staffUserId) {
        List<ServiceAppointment> appointments = serviceAppointmentRepository.findByAssignedStaffId(staffUserId);
        return appointments.stream()
                .map(this::mapToDTO)
                .sorted(Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    @Transactional
    public ServiceAppointment assignStaffToServiceAppointment(Long appointmentId, Long staffUserId) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found with ID: " + appointmentId));
        
        User staffUser = userRepository.findById(staffUserId)
                .orElseThrow(() -> new RuntimeException("Staff user not found with ID: " + staffUserId));

        if (!"STAFF".equals(staffUser.getRole())) {
            throw new IllegalArgumentException("Selected user is not a staff member.");
        }
        if (!staffUser.isEnabled()){
            throw new IllegalArgumentException("Selected staff member account is not enabled.");
        }

        appointment.setAssignedStaff(staffUser);
        return serviceAppointmentRepository.save(appointment);
    }
    
    @Transactional
    public ServiceAppointment confirmServiceAppointmentByStaff(Long appointmentId, User performingStaffUser) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found: " + appointmentId));

        // Authorization Check:
        // 1. Is the staff member directly assigned?
        boolean isAssigned = appointment.getAssignedStaff() != null && appointment.getAssignedStaff().getId().equals(performingStaffUser.getId());
        
        // 2. If not directly assigned, are they qualified for AT LEAST ONE of the services in this appointment?
        boolean isQualified = false;
        if (!isAssigned) {
            Staff staffProfile = staffRepository.findByUserAccountId(performingStaffUser.getId())
                .orElseThrow(() -> new SecurityException("Staff profile not found for user.")); // Or handle differently
            
            Set<Long> qualifiedServiceIds = staffProfile.getQualifiedServices().stream()
                                            .map(com.clinic.appointment_system.model.Service::getId)
                                            .collect(Collectors.toSet());
            
            isQualified = appointment.getServices().stream()
                            .anyMatch(serviceInAppointment -> qualifiedServiceIds.contains(serviceInAppointment.getId()));
        }

        if (!isAssigned && !isQualified) {
            throw new SecurityException("Staff member is not authorized to manage this service appointment. Not assigned or not qualified for the service type(s).");
        }

        if (!"Pending".equalsIgnoreCase(appointment.getStatus())) {
            throw new IllegalStateException("Only Pending service appointments can be confirmed. Current status: " + appointment.getStatus());
        }
        appointment.setStatus("Confirmed");
        // ... (send email, etc.) ...
        return serviceAppointmentRepository.save(appointment);
    }


 // Method to get Service Appointments that are Pending or Confirmed,
    // for which the given staff member is qualified, and that are not yet assigned OR assigned to this staff member.
    // This helps staff see what they can work on or are already assigned.
    public List<ServiceAppointmentDTO> getActionableServiceAppointmentsForStaff(User staffUser) {
        Staff staffProfile = staffRepository.findByUserAccountId(staffUser.getId())
            .orElseThrow(() -> new RuntimeException("Staff profile not found for user: " + staffUser.getEmail()));
        
        Set<Long> qualifiedServiceIds = staffProfile.getQualifiedServices().stream()
                                        .map(com.clinic.appointment_system.model.Service::getId)
                                        .collect(Collectors.toSet());

        if (qualifiedServiceIds.isEmpty()) {
            return new ArrayList<>(); // Staff not qualified for any service
        }

        return serviceAppointmentRepository.findAll().stream()
            .filter(sa -> "Pending".equalsIgnoreCase(sa.getStatus()) || "Confirmed".equalsIgnoreCase(sa.getStatus())) // Actionable statuses
            .filter(sa -> sa.getAssignedStaff() == null || sa.getAssignedStaff().getId().equals(staffUser.getId())) // Unassigned OR assigned to current staff
            .filter(sa -> { // Staff must be qualified for at least one service in the appointment
                if (sa.getServices() == null || sa.getServices().isEmpty()) return false;
                return sa.getServices().stream().anyMatch(s -> qualifiedServiceIds.contains(s.getId()));
            })
            .map(this::mapToDTO) // Assuming mapToDTO populates all necessary DTO fields
            .sorted(Comparator.comparing(ServiceAppointmentDTO::getAppointmentDate, Comparator.nullsLast(Comparator.naturalOrder())))
            .collect(Collectors.toList());
    }


    @Transactional
    public ServiceAppointment completeAndAssignStaffOnCompletion(Long appointmentId, User completingStaff, String notes) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Service Appointment not found with ID: " + appointmentId));

        if (!"STAFF".equals(completingStaff.getRole())) {
            throw new SecurityException("User performing action is not staff.");
        }

        // Authorization: Check if the staff member is qualified for the service(s)
        Staff staffProfile = staffRepository.findByUserAccountId(completingStaff.getId())
                .orElseThrow(() -> new SecurityException("Staff profile not found for user: " + completingStaff.getEmail()));

        Set<Long> staffQualifiedServiceIds = staffProfile.getQualifiedServices().stream()
                                             .map(com.clinic.appointment_system.model.Service::getId)
                                             .collect(Collectors.toSet());

        boolean isQualified = appointment.getServices().stream()
                                .allMatch(serviceInAppointment -> staffQualifiedServiceIds.contains(serviceInAppointment.getId()));
        // Changed to allMatch - staff should be qualified for ALL services in the appointment bundle they are completing.

        if (!isQualified) {
            String serviceNamesInAppointment = appointment.getServices().stream()
                .map(com.clinic.appointment_system.model.Service::getName)
                .collect(Collectors.joining(", "));
            throw new SecurityException("Staff member " + completingStaff.getEmail() +
                                        " is not qualified for all services (" + serviceNamesInAppointment + 
                                        ") in this appointment (ID: " + appointmentId + ").");
        }

        // Check current status of the appointment
        if (!("Pending".equalsIgnoreCase(appointment.getStatus()) || "Confirmed".equalsIgnoreCase(appointment.getStatus()))) {
            throw new IllegalStateException("Service Appointment (ID: " + appointmentId +
                                            ") cannot be marked as 'Done' from its current status: " + appointment.getStatus() +
                                            ". It must be 'Pending' or 'Confirmed'.");
        }

        appointment.setAssignedStaff(completingStaff);
        appointment.setStatus("Done");
        // If you add a 'completedAt' timestamp field to ServiceAppointment:
        // appointment.setCompletedAt(LocalDateTime.now()); 

        ServiceAppointment savedAppointment = serviceAppointmentRepository.save(appointment);
        
        // Optional: Send completion email to patient
        try {
            if (appointment.getPatient() != null && appointment.getPatient().getEmail() != null) {
                String subject = "Your Service Appointment is Completed";
                String serviceNames = appointment.getServices().stream().map(com.clinic.appointment_system.model.Service::getName).collect(Collectors.joining(", "));
                String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\n" +
                              "Your service appointment for: " + serviceNames + "\n" +
                              "Scheduled on: " + appointment.getAppointmentDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' HH:mm")) + "\n" +
                              "has been completed by our staff, " + completingStaff.getFirstName() + " " + completingStaff.getLastName() + ".\n\n" +
                              (notes != null && !notes.trim().isEmpty() ? "Notes from staff: " + notes + "\n\n" : "") +
                              "Thank you for choosing Our Clinic.";
                emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);
            }
        } catch (Exception e) {
             System.err.println("Failed to send service completion email for service appointment " + appointmentId + ": " + e.getMessage());
        }

        return savedAppointment;
    }
    
    public List<ServiceAppointment> getServiceAppointmentsForPatient(Long patientId) {
        // Assuming patientId is on the ServiceAppointment -> Patient relation
        // If your repository doesn't have this, you might need a custom query
        // or fetch all and filter (less efficient for large data).
        // For now, assuming a method in the repository:
        return serviceAppointmentRepository.findByPatientPatientIdOrderByAppointmentDateDesc(patientId);
    }
    
    @Transactional
    public ServiceResult saveDetailedServiceResult(Long appointmentId, User completingStaff, ServiceResultInputDTO resultInput) {
        ServiceAppointment appointment = serviceAppointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Service Appointment not found with ID: " + appointmentId));

        if (!"STAFF".equals(completingStaff.getRole())) {
            throw new AccessDeniedException("User performing action is not authorized staff.");
        }

        Staff staffProfile = staffRepository.findByUserAccountId(completingStaff.getId())
                .orElseThrow(() -> new AccessDeniedException("Staff profile not found for user: " + completingStaff.getEmail()));

        Set<Long> staffQualifiedServiceIds = staffProfile.getQualifiedServices().stream()
                                             .map(com.clinic.appointment_system.model.Service::getId)
                                             .collect(Collectors.toSet());

        boolean isQualifiedForAllServicesInAppointment = appointment.getServices().stream()
                                    .allMatch(serviceInAppointment -> staffQualifiedServiceIds.contains(serviceInAppointment.getId()));

        if (!isQualifiedForAllServicesInAppointment) {
            String serviceNamesInAppointment = appointment.getServices().stream()
                .map(com.clinic.appointment_system.model.Service::getName)
                .collect(Collectors.joining(", "));
            throw new AccessDeniedException("Staff member " + completingStaff.getEmail() +
                                            " is not qualified for all services (" + serviceNamesInAppointment +
                                            ") in this appointment (ID: " + appointmentId + ").");
        }
        
        if (!appointment.getAppointmentDate().toLocalDate().equals(LocalDate.now())) {
            throw new IllegalStateException("Service appointments can only be completed and results submitted on the day of the appointment. Appointment date: " + appointment.getAppointmentDate().toLocalDate() + ", Current date: " + LocalDate.now());
        }

        if (!("Pending".equalsIgnoreCase(appointment.getStatus()) || "Confirmed".equalsIgnoreCase(appointment.getStatus()))) {
            throw new IllegalStateException("Service Appointment (ID: " + appointmentId +
                                            ") cannot be marked as 'Done' or have results submitted from its current status: " + appointment.getStatus() +
                                            ". It must be 'Pending' or 'Confirmed'.");
        }
        
        // Check if a result already exists, if so, update it (or decide on your policy for updates)
        ServiceResult serviceResult = appointment.getResult();
        if (serviceResult == null) {
            serviceResult = new ServiceResult();
            serviceResult.setServiceAppointment(appointment);
        }
        
        serviceResult.setEnteredByStaff(completingStaff);
        serviceResult.setResultEntryTimestamp(LocalDateTime.now()); // Always update/set timestamp
        serviceResult.setOverallSummaryOrInterpretation(resultInput.getOverallSummaryOrInterpretation());
        serviceResult.setSpecimenCollectionTimestamp(resultInput.getSpecimenCollectionTimestamp()); // Will be null if not provided
        serviceResult.setTestPanelType(resultInput.getTestPanelType()); // For Drug Test
        serviceResult.setExamType(resultInput.getExamType());           // For Ultrasound
        serviceResult.setExternalReportUrl(resultInput.getExternalReportUrl());
        serviceResult.setAttachmentDescription(resultInput.getAttachmentDescription());

        // Clear existing parameters before adding new ones to avoid duplicates if updating
        serviceResult.getParameters().clear(); 
        if (resultInput.getParameters() != null) {
            for (ParameterInputDTO paramDTO : resultInput.getParameters()) {
                ServiceResultParameter parameter = new ServiceResultParameter();
                parameter.setParameterName(paramDTO.getParameterName());
                parameter.setValueString(paramDTO.getValueString());
                parameter.setValueNumeric(paramDTO.getValueNumeric());
                parameter.setValueBoolean(paramDTO.getValueBoolean());
                parameter.setUnit(paramDTO.getUnit());
                parameter.setReferenceRange(paramDTO.getReferenceRange());
                if (paramDTO.getInterpretationFlag() != null && !paramDTO.getInterpretationFlag().trim().isEmpty()) {
                    try {
                        parameter.setInterpretationFlag(ResultInterpretationFlag.valueOf(paramDTO.getInterpretationFlag().toUpperCase()));
                    } catch (IllegalArgumentException e) {
                        System.err.println("Invalid interpretation flag: " + paramDTO.getInterpretationFlag() + " for parameter " + paramDTO.getParameterName());
                        // Optionally set a default or leave null
                    }
                }
                parameter.setDisplayOrder(paramDTO.getDisplayOrder());
                serviceResult.addParameter(parameter); // This sets the bidirectional link
            }
        }

        ServiceResult savedResult = serviceResultRepository.save(serviceResult); // Save the result (and its parameters due to cascade)

        appointment.setResult(savedResult); // Link result to appointment
        appointment.setAssignedStaff(completingStaff);
        appointment.setStatus("Done");
        // if appointment has completedAt field: appointment.setCompletedAt(LocalDateTime.now());
        serviceAppointmentRepository.save(appointment);

        // Optional: Send completion email
        // ... (email logic as before, can now include a note that results are available)

        return savedResult;
    }

}