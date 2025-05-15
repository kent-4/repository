package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.ClinicSettings;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.web.server.ResponseStatusException;
import com.clinic.appointment_system.repository.AppointmentRepository;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    private ServiceService serviceService;
    
    
    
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

    public boolean addDoctor(@Valid Doctor doctor, String password, BindingResult bindingResult, 
                           HttpServletRequest request) {
        if (bindingResult.hasErrors()) {
            return false;
        }

        // 1. Save the doctor using DoctorService
        doctorService.saveDoctor(doctor);

        // 2. Create the user using UserService
        User user = new User();
        user.setEmail(doctor.getEmail()); // Use email as username
        user.setPassword(password); // Password will be encoded in UserService
        user.setRole("DOCTOR");
        user.setRelatedId(doctor.getDoctorId()); // Link the doctor

        // 3. Generate Verification Token
        String verificationToken = UUID.randomUUID().toString();
        user.setVerificationToken(verificationToken);
        user.setEnabled(false); // Initially disabled

        // 4. Store User in Temporary Storage
        unverifiedUsers.put(user.getEmail(), user);

        // 5. Send confirmation email (with verification link)
        String verificationUrl = getVerificationUrl(request, verificationToken, user.getEmail());
        String subject = "Verify your Doctor Account";
        String text = "Please click the following link to verify your doctor account: " + verificationUrl;
        emailService.sendEmail(doctor.getEmail(), subject, text);

        return true;
    }

    private String getVerificationUrl(HttpServletRequest request, String token, String email) {
        String baseUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
        return baseUrl + "/verify-doctor?token=" + token + "&email=" + email;
    }

    public boolean addAdmin(@Valid User user, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return false;
        }
        user.setRole("ADMIN");
        userService.saveUser(user);
        return true;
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