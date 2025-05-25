package com.clinic.appointment_system.service;

import com.clinic.appointment_system.dto.AdminAppointmentDTO;
import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.ClinicSettings;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.model.User;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BindingResult;
import org.springframework.web.server.ResponseStatusException;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.StaffRepository;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
public class AdminService {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private DoctorService doctorService;

    @Autowired
    private UserService userService;

    @Autowired
    private ClinicSettingsService clinicSettingsService;

    @Autowired
    private ServiceService serviceService; // Renamed from serviceService
    @Autowired
    private StaffRepository staffRepository; // New
    @Autowired
    private PasswordEncoder passwordEncoder; // For encoding password
    
    @Transactional
    public boolean reconfirmMissedAppointment(Long appointmentId, LocalDateTime newAppointmentDate, String newReason) {
        try {
            appointmentService.reconfirmMissedAppointment(appointmentId, newAppointmentDate, newReason);
            return true;
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Log error or handle appropriately
            System.err.println("Error reconfirming appointment: " + e.getMessage());
            return false;
        }
    }
    
    public long getMissedAppointmentCount() {
        List<Appointment> missedAppointments = appointmentRepository.findByStatus("Missed");
        return missedAppointments.size();
        // Or if using countByStatus: return appointmentRepository.countByStatus("Missed");
    }

    public long getNoShowAppointmentCount() {
        List<Appointment> noShowAppointments = appointmentRepository.findByStatus("No Show");
        return noShowAppointments.size();
        // Or if using countByStatus: return appointmentRepository.countByStatus("No Show");
    }

    // Temporary storage for unverified users (for demonstration)
    private final Map<String, User> unverifiedUsers = new HashMap<>();

    /**
     * Checks if any admin users exist in the system
     * 
     * @return boolean indicating whether admin users exist
     */
    public boolean adminExists() {
        List<User> admins = userService.findAllAdmins();
        return !admins.isEmpty();
    }

    /**
     * Creates the first admin user during system setup
     * 
     * @param user The user to be created as the first admin
     * @param bindingResult Validation results
     * @return boolean indicating success or failure
     */
    public boolean createFirstAdmin(@Valid User user, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return false;
        }
        
        // Check if any admin already exists
        if (adminExists()) {
            // If admin exists, this method should not be used
            return false;
        }
        
        user.setRole("ADMIN");
        user.setEnabled(true); // First admin is automatically enabled
        userService.saveUser(user);
        
        // Initialize basic clinic settings if needed
        initializeDefaultSettings();
        
        return true;
    }
    
    /**
     * Initialize default clinic settings for first-time setup
     */
    private void initializeDefaultSettings() {
        if (clinicSettingsService.getAllSettings().isEmpty()) {
            List<ClinicSettings> defaultSettings = new ArrayList<>();
            String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
            
            for (String day : days) {
                ClinicSettings setting = new ClinicSettings();
                setting.setDayOfWeek(day);
                setting.setOpeningTime(LocalTime.of(9, 0)); // Default 9 AM
                setting.setClosingTime(LocalTime.of(17, 0)); // Default 5 PM
                defaultSettings.add(setting);
            }
            
            clinicSettingsService.saveSettings(defaultSettings);
        }
    }

    // Existing methods...
    public List<ClinicSettings> getAllSettings() {
        return clinicSettingsService.getAllSettings();
    }

    public void saveSettings(List<ClinicSettings> settings) {
        clinicSettingsService.saveSettings(settings);
    }

    public void saveClinicSettings(List<Long> ids, List<String> days, 
                                  List<String> openingTimes, List<String> closingTimes) {
        List<ClinicSettings> updatedSettings = new ArrayList<>();

        for (int i = 0; i < ids.size(); i++) {
            ClinicSettings setting = new ClinicSettings();
            setting.setId(ids.get(i));
            setting.setDayOfWeek(days.get(i));
            setting.setOpeningTime(LocalTime.parse(openingTimes.get(i)));
            setting.setClosingTime(LocalTime.parse(closingTimes.get(i)));
            updatedSettings.add(setting);
        }

        clinicSettingsService.saveSettings(updatedSettings);
    }

    public List<Service> getAllServices() {
        return serviceService.getAllServices();
    }

    public boolean saveService(@Valid Service service, BindingResult result) {
        if (result.hasErrors()) {
            return false;
        }
        serviceService.saveService(service);
        return true;
    }

    public void deleteService(Long id) {
        serviceService.deleteService(id);
    }

    public List<Appointment> getAllAppointments() {
        return appointmentService.findAll();
    }

    public List<Doctor> getAllDoctors() {
        return doctorService.getAllDoctors();
    }

    public boolean confirmAppointment(Long id) {
        Appointment appointment = appointmentService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        appointment.setStatus("Confirmed");
        appointmentService.saveAppointment(appointment);

        // Send confirmation email
        String subject = "Your Appointment is Confirmed";
        String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour appointment on " + 
                appointment.getAppointmentDate() + " is confirmed.";
        emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);

        return true;
    }

    public boolean cancelAppointment(Long id) {
        Appointment appointment = appointmentService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        appointment.setStatus("Cancelled");
        appointmentService.saveAppointment(appointment);

        // Send cancellation email
        String subject = "Your Appointment is Cancelled";
        String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour appointment on " + 
                appointment.getAppointmentDate() + " has been cancelled.";
        emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);

        return true;
    }


    // In com.clinic.appointment_system.service.AdminService
public boolean markAppointmentDone(Long id) {
    Appointment appointment = appointmentService.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

    appointment.setStatus("Done");
    appointmentService.saveAppointment(appointment);

    // Send completion email
    String subject = "Your Appointment is Completed";
    String text = "Dear " + appointment.getPatient().getFirstName() + ",\n\nYour appointment on " + 
            appointment.getAppointmentDate() + " has been marked as completed.";
    emailService.sendEmail(appointment.getPatient().getEmail(), subject, text);

    return true;
}

@Transactional
public boolean addDoctor(@Valid Doctor doctor, User userDetails, String plainPassword, BindingResult doctorBindingResult, HttpServletRequest request) {
    if (doctorBindingResult.hasErrors()) {
        return false;
    }
    if (userService.findByEmail(doctor.getEmail()).isPresent()) {
        doctorBindingResult.rejectValue("email", "email.exists", "This email address is already registered for the doctor.");
        return false;
    }
    
    // Save doctor first to get ID
    doctorService.saveDoctor(doctor); // Assuming doctorRepository is autowired in AdminService or DoctorService handles this

    User user = new User();
    user.setFirstName(doctor.getFirstName());
    user.setLastName(doctor.getLastName());
    user.setEmail(doctor.getEmail());
    user.setPassword(passwordEncoder.encode(plainPassword)); // Encode password
    user.setRole("DOCTOR");
    user.setRelatedId(doctor.getDoctorId()); // Link to Doctor entity
    user.setEnabled(false); // Require email verification
    user.setVerificationToken(UUID.randomUUID().toString());

    userService.saveUser(user);

    String verificationUrl = getVerificationUrl(request, user.getVerificationToken(), user.getEmail(), "/verify-doctor");
    String subject = "Verify your Doctor Account";
    String text = "Welcome to Our Clinic, Dr. " + doctor.getLastName() + "!\n\nPlease click the following link to verify your doctor account: " + verificationUrl;
    try {
        emailService.sendEmail(user.getEmail(), subject, text);
    } catch (Exception e) {
        System.err.println("Failed to send verification email to " + user.getEmail() + ": " + e.getMessage());
        // Consider how to handle this (e.g., log, notify admin)
    }
    return true;
}
    
    
    @Transactional
    public boolean addStaff(@Valid User staffUserDetails, String plainPassword, BindingResult userBindingResult, HttpServletRequest request) {
        if (userBindingResult.hasErrors()) {
            return false; // Validation errors on User object (e.g., blank name/email)
        }

        if (userService.findByEmail(staffUserDetails.getEmail()).isPresent()) {
            userBindingResult.rejectValue("email", "email.exists", "This email address is already registered.");
            return false;
        }

        // 1. Create and save the User account
        staffUserDetails.setRole("STAFF");
        staffUserDetails.setPassword(passwordEncoder.encode(plainPassword)); // Ensure password is encoded
        staffUserDetails.setEnabled(false); // Staff must verify email
        staffUserDetails.setVerificationToken(UUID.randomUUID().toString());
        User savedUserAccount = userService.saveUser(staffUserDetails);

        // 2. Create the Staff entity and link it to the User account
        Staff newStaff = new Staff();
        newStaff.setUserAccount(savedUserAccount);
        // Set any other Staff-specific details if they exist on the Staff entity
        // e.g., newStaff.setEmployeeNumber("EMP123");
        staffRepository.save(newStaff);

        // 3. Update User's relatedId with the new Staff ID
        savedUserAccount.setRelatedId(newStaff.getStaffId());
        userService.saveUser(savedUserAccount); // Save user again to update relatedId (ensure saveUser handles this well or use a specific update method)

        // 4. Send verification email
        String verificationUrl = getVerificationUrl(request, savedUserAccount.getVerificationToken(), savedUserAccount.getEmail(), "/verify-staff");
        String subject = "Verify your Staff Account - Our Clinic";
        String text = "Welcome to the Our Clinic team, " + savedUserAccount.getFirstName() + "!\n\n"
                    + "Please click the following link to verify your staff account: " + verificationUrl;
        try {
            emailService.sendEmail(savedUserAccount.getEmail(), subject, text);
        } catch (Exception e) {
            System.err.println("Failed to send verification email to " + savedUserAccount.getEmail() + ": " + e.getMessage());
            // Optionally: add error to bindingResult or throw a custom exception
            userBindingResult.reject("email.send.error", "Staff account created, but failed to send verification email. Please contact support.");
            // Decide if this constitutes a failure of the whole operation
        }
        return true;
    }

    private String getVerificationUrl(HttpServletRequest request, String token, String email, String verificationPath) {
        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int serverPort = request.getServerPort();
        String contextPath = request.getContextPath(); // Usually empty for Spring Boot embedded
        
        StringBuilder baseUrl = new StringBuilder();
        baseUrl.append(scheme).append("://").append(serverName);
        if ((scheme.equals("http") && serverPort != 80) || (scheme.equals("https") && serverPort != 443)) {
            baseUrl.append(":").append(serverPort);
        }
        baseUrl.append(contextPath); // Add context path if any

        return baseUrl.toString() + verificationPath + "?token=" + token + "&email=" + email;
    }

    public boolean addAdmin(@Valid User user, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return false;
        }
        user.setRole("ADMIN");
        userService.saveUser(user);
        return true;
    }
    
    public List<Staff> getAllStaffEntities() {
        return staffRepository.findAll();
    }
    
    public User getStaffUserById(Long userId) {
        User user = userService.getUserById(userId);
        if (user != null && "STAFF".equals(user.getRole())) {
            return user;
        }
        return null;
    }
    
    public List<AdminAppointmentDTO> getPendingServiceReferrals() {
        // Define which statuses are considered "pending" for staff/admin action
        List<String> pendingReferralStatuses = List.of("Pending Staff Action", "Patient Contacted", "Awaiting Patient Response");
        // Fetch appointments that require follow-up OR are in one of the pending statuses
        // This ensures both newly flagged and actively managed referrals are caught.
        List<Appointment> referrals = appointmentRepository.findByInternalReferralStatusInOrderByServiceRecommendationTimestampDesc(pendingReferralStatuses);

        // Alternative or complementary query:
        // List<Appointment> requiresFollowUp = appointmentRepository.findByRequiresServiceBookingFollowUpTrueOrderByServiceRecommendationTimestampDesc();
        // You might want to merge these lists or refine the query based on exact needs.
        // For now, relying on internalReferralStatus is more specific.

        return referrals.stream().map(AdminAppointmentDTO::new).collect(Collectors.toList());
    }

    @Transactional
    public Appointment updateInternalReferralStatus(Long appointmentId, String newStatus, User staffOrAdminUser) {
        // staffOrAdminUser can be used for logging/auditing who made the change if needed.
        Appointment appointment = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new EntityNotFoundException("Appointment (for referral) not found with ID: " + appointmentId));

        appointment.setInternalReferralStatus(newStatus);

        // If status implies completion of follow-up, set flag to false
        if ("Services Booked by Staff/Patient".equals(newStatus) || 
            "Patient Declined".equals(newStatus) || 
            "Follow-up Complete".equals(newStatus) ||
            "Referral Cancelled".equals(newStatus)) { // Added a potential "Referral Cancelled"
            appointment.setRequiresServiceBookingFollowUp(false);
        } else {
            // For other active statuses like "Patient Contacted", keep follow-up true
            appointment.setRequiresServiceBookingFollowUp(true);
        }

        return appointmentRepository.save(appointment);
    }


    public Map<String, User> getUnverifiedUsers() {
        return unverifiedUsers;
    }
    
 // Method to get all appointments with "Pending" status
    public List<Appointment> getPendingAppointments() {
        return appointmentRepository.findByStatus("Pending");
    }

    // Method to get all appointments with "Confirmed" status
    public List<Appointment> getConfirmedAppointments() {
        return appointmentRepository.findByStatus("Confirmed");
    }

    // Method to get all appointments with "Done" status
    public List<Appointment> getDoneAppointments() {
        return appointmentRepository.findByStatus("Done");
    }
    
//  new filtering methods for advanced query.
    
    public List<Appointment> getAppointmentsWithFilters(
            LocalDateTime startDate, 
            LocalDateTime endDate, 
            Long doctorId, 
            String status) {
        return appointmentService.findAppointmentsWithFilters(startDate, endDate, doctorId, status);
    }
    
    public List<Appointment> getUpcomingAppointments(int days) {
        return appointmentService.getUpcomingAppointments(days);
    }
    
    public List<Appointment> getAppointmentsByMonth(int year, int month) {
        return appointmentService.getAppointmentsByMonth(year, month);
    }
    
    public List<Appointment> getTodaysAppointments() {
        return appointmentService.getTodaysAppointments();
    }
    
    public List<Appointment> getCurrentWeekAppointments() {
        return appointmentService.getCurrentWeekAppointments();
    }
    
    public List<Appointment> getDoctorAppointmentsByDate(Long doctorId, LocalDateTime date) {
        return appointmentService.getDoctorAppointmentsByDate(doctorId, date);
    }
    
}