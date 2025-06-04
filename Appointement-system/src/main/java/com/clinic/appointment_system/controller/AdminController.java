package com.clinic.appointment_system.controller;

import com.clinic.appointment_system.dto.ServiceAppointmentDTO; // Keep
import com.clinic.appointment_system.model.Appointment;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.Patient;
import com.clinic.appointment_system.model.Referral; // Added
import com.clinic.appointment_system.model.ReferralStatus;
import com.clinic.appointment_system.model.ReferralType; // Added
import com.clinic.appointment_system.model.Service;
import com.clinic.appointment_system.model.ServiceAppointment;
import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.AppointmentRepository;
import com.clinic.appointment_system.repository.ServiceAppointmentRepository;
import com.clinic.appointment_system.repository.ServiceRepository;
import com.clinic.appointment_system.repository.StaffRepository;
import com.clinic.appointment_system.service.AdminService;
import com.clinic.appointment_system.service.AppointmentService;
import com.clinic.appointment_system.service.EmailService;
import com.clinic.appointment_system.service.PdfGenerationService; // Added
import com.clinic.appointment_system.service.ReferralService;
import com.clinic.appointment_system.service.ServiceAppointmentService;
import com.clinic.appointment_system.service.ServiceService;
import com.clinic.appointment_system.service.StaffService;
// --- New DTO Imports ---
import com.clinic.appointment_system.dto.AdminAppointmentDTO;
import com.clinic.appointment_system.dto.AdminDoctorDTO;
import com.clinic.appointment_system.dto.AdminDoctorReferralDTO;
import com.clinic.appointment_system.dto.AdminServiceDTO;
import com.clinic.appointment_system.dto.AdminServiceReferralDTO;
import com.clinic.appointment_system.dto.AdminStaffDTO;
import com.clinic.appointment_system.dto.AdminUserDTO;
import com.clinic.appointment_system.service.UserService; // Need this service
import com.lowagie.text.DocumentException; // Added

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders; // Added
import org.springframework.http.HttpStatus; // Added
import org.springframework.http.MediaType; // Added
import org.springframework.http.ResponseEntity; // Added
import org.springframework.security.access.AccessDeniedException; // Added
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException; // Added
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator; // For sorting ServiceAppointments if needed
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors; // For mapping to DTOs

@Controller
// Optional: Add a base mapping for all admin routes
// @RequestMapping("/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Autowired
    private ServiceAppointmentService serviceAppointmentService;
    
    @Autowired
    private AppointmentService appointmentService;

    @Autowired // Inject UserService to fetch Admins
    private UserService userService;
    
    @Autowired
    private StaffRepository staffRepository; // For fetching Staff entity
    @Autowired
    private ServiceRepository serviceRepository; // For fetching all clinic services
    @Autowired
    private StaffService staffService; // New service to handle staff-service logic
    
    @Autowired
    private ServiceService serviceService; // Ensure this is autowired
    
    @Autowired
    private AppointmentRepository appointmentRepository; // Ensure this is autowired
    
    @Autowired
    private ServiceAppointmentRepository serviceAppointmentRepository;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private ReferralService referralService;
    
    @Autowired
    private PdfGenerationService pdfGenerationService;


    // =============================================
    // == Main Dashboard View & Initial Data Load ==
    // =============================================
    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        // --- Fetch Data ---
        List<Doctor> doctorEntities = adminService.getAllDoctors();
        List<Service> serviceEntities = adminService.getAllServices();
        List<Appointment> appointmentEntities = adminService.getAllAppointments(); // Fetch full entities for calculations/initial display
        List<ServiceAppointmentDTO> serviceAppointmentDTOs = serviceAppointmentService.getAllServiceAppointments(); // Already DTOs
        List<User> adminEntities = userService.findAllAdmins(); // Fetch Admins
        List<Staff> staffEntities = adminService.getAllStaffEntities();

        // --- Map to DTOs for the Model ---
        List<AdminDoctorDTO> doctorDTOs = doctorEntities.stream().map(AdminDoctorDTO::new).collect(Collectors.toList());
        List<AdminServiceDTO> serviceDTOs = serviceEntities.stream().map(AdminServiceDTO::new).collect(Collectors.toList());
        List<AdminAppointmentDTO> appointmentDTOs = appointmentEntities.stream().map(AdminAppointmentDTO::new).collect(Collectors.toList());
        List<AdminUserDTO> adminUserDTOs = adminEntities.stream().map(AdminUserDTO::new).collect(Collectors.toList());
        List<AdminStaffDTO> staffDTOs = staffEntities.stream().map(AdminStaffDTO::new).collect(Collectors.toList());

        // --- Add DTOs and other data to Model ---
        model.addAttribute("doctors", doctorDTOs); // Use DTO list
        model.addAttribute("services", serviceDTOs); // Use DTO list
        model.addAttribute("settings", adminService.getAllSettings()); // Keep as is
        model.addAttribute("admins", adminUserDTOs); // Use DTO list for Admins tab
        model.addAttribute("staffMembers", staffDTOs);
        
        List<AdminDoctorReferralDTO> doctorReferrals = referralService.getAllDoctorReferralsForAdmin();
        model.addAttribute("doctorReferrals", doctorReferrals);
        model.addAttribute("allReferralStatuses", ReferralStatus.values()); // For status update dropdown

        // Initial rendering data for specific tabs (using DTOs)
        model.addAttribute("appointments", appointmentDTOs); // Use DTO list
        model.addAttribute("bookedServices", serviceAppointmentDTOs); // Already DTOs
        
        List<User> allStaffUsers = userService.findAllUsers().stream()
                .filter(u -> "STAFF".equals(u.getRole()) && u.isEnabled())
                .collect(Collectors.toList());
            model.addAttribute("availableStaffForAssignment", allStaffUsers);
        

        // --- Analytics Data Calculation (can still use full entities here if easier) ---
        // Using appointmentEntities fetched earlier
        Map<String, Integer> appointmentStatusCount = new HashMap<>();
        appointmentStatusCount.put("Pending", (int) appointmentEntities.stream().filter(a -> "Pending".equalsIgnoreCase(a.getStatus())).count());
        appointmentStatusCount.put("Confirmed", (int) appointmentEntities.stream().filter(a -> "Confirmed".equalsIgnoreCase(a.getStatus())).count());
        appointmentStatusCount.put("Done", (int) appointmentEntities.stream().filter(a -> "Done".equalsIgnoreCase(a.getStatus())).count());
        appointmentStatusCount.put("Cancelled", (int) appointmentEntities.stream().filter(a -> "Cancelled".equalsIgnoreCase(a.getStatus())).count()); // Added Cancelled count
        appointmentStatusCount.put("Missed", (int) adminService.getMissedAppointmentCount());
        appointmentStatusCount.put("No Show", (int) adminService.getNoShowAppointmentCount());
        model.addAttribute("appointmentStatusCount", appointmentStatusCount);
        model.addAttribute("missedAppointmentCount", adminService.getMissedAppointmentCount());
        model.addAttribute("noShowAppointmentCount", adminService.getNoShowAppointmentCount());

        double completionRate = calculateCompletionRate(appointmentEntities); // Helper method uses entities
        model.addAttribute("completionRate", completionRate);
        // Add more stats as needed for initial view...
        
     // ADD THIS: Fetch pending service referrals
        List<AdminServiceReferralDTO> serviceReferralsForAdmin = referralService.getAllServiceReferralsForAdmin();
        model.addAttribute("serviceReferrals", serviceReferralsForAdmin); // ++ Use this new attribute in Thymeleaf ++
         model.addAttribute("appointmentStatusCount", calculateAppointmentStatusCounts(appointmentEntities)); // Assuming you have this helper
        model.addAttribute("completionRate", calculateCompletionRate(appointmentEntities));
        model.addAttribute("missedAppointmentCount", appointmentEntities.stream().filter(a -> "Missed".equalsIgnoreCase(a.getStatus())).count());
        model.addAttribute("noShowAppointmentCount", appointmentEntities.stream().filter(a -> "No Show".equalsIgnoreCase(a.getStatus())).count());



        return "admin-dashboard"; // Renders the main dashboard HTML
    }
    
    @PostMapping("/admin/appointments/{id}/reconfirm")
    public String reconfirmMissedAppointment(
            @PathVariable Long id,
            @RequestParam("newAppointmentDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime newAppointmentDate,
            @RequestParam(name = "newReason", required = false) String newReason,
            RedirectAttributes redirectAttributes) {

        boolean success = adminService.reconfirmMissedAppointment(id, newAppointmentDate, newReason);
        if (success) {
            redirectAttributes.addFlashAttribute("successMessage", "Appointment ID " + id + " has been reconfirmed for the new date/time.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to reconfirm appointment ID " + id + ". It might not be in a 'Missed' or 'No Show' state, or the new date is invalid.");
        }
        return "redirect:/admin/dashboard#appointments";
    }
    
 // ADD THIS: Endpoint for admin to update doctor referral status
    @PostMapping("/admin/doctor-referrals/{referralId}/update-status")
    public String updateDoctorReferralStatus(@PathVariable Long referralId,
                                           @RequestParam ReferralStatus status,
                                           @RequestParam(required = false) String adminNotes, // Optional notes
                                           RedirectAttributes redirectAttributes) {
        try {
            referralService.updateReferralStatusByAdmin(referralId, status, adminNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Status for Doctor Referral ID " + referralId + " updated to '" + status + "'.");
        } catch (EntityNotFoundException enfe) {
            redirectAttributes.addFlashAttribute("errorMessage", enfe.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating doctor referral status: " + e.getMessage());
            e.printStackTrace();
        }
        return "redirect:/admin/dashboard#doctor-referrals"; // Redirect to the new tab
    }
    
 // Helper method if not already present and globally accessible
    private Map<String, Integer> calculateAppointmentStatusCounts(List<Appointment> appointments) {
        Map<String, Integer> counts = new HashMap<>();
        if (appointments == null) return counts;
        for (Appointment appointment : appointments) {
            counts.merge(appointment.getStatus(), 1, Integer::sum);
        }
        return counts;
    }
    
    @PostMapping("/admin/referrals/direct-book-service")
    public String directBookServiceForReferral(
            @RequestParam("originatingConsultationId") Long originatingConsultationId,
            @RequestParam("selectedServiceIds") List<Long> selectedServiceIds, // These are the services confirmed by admin
            @RequestParam("serviceStartTimestamp") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime serviceStartTimestamp,
            // Optional: @RequestParam(name="assignedStaffUserId", required=false) Long assignedStaffUserId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            User currentAdmin = userService.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Admin user not found."));

            Appointment consultation = appointmentRepository.findById(originatingConsultationId)
                .orElseThrow(() -> new EntityNotFoundException("Originating consultation not found: " + originatingConsultationId));

            Patient patient = consultation.getPatient();
            if (patient == null) {
                throw new IllegalStateException("Patient not found for the consultation.");
            }

            List<com.clinic.appointment_system.model.Service> servicesToBook = serviceService.getAllServices().stream()
                .filter(s -> selectedServiceIds.contains(s.getId()))
                .collect(Collectors.toList());

            if (servicesToBook.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "No valid services selected for booking.");
                return "redirect:/admin/dashboard#referrals";
            }

            // Validate slot availability AGAIN at the time of booking
            long currentBookingsForSlot = serviceAppointmentRepository.countActiveServicesForSlot(serviceStartTimestamp);
            if (currentBookingsForSlot >= ServiceAppointmentService.MAX_CONCURRENT_SERVICES_PER_SLOT) {
                redirectAttributes.addFlashAttribute("errorMessage", "The selected service slot ("+ serviceStartTimestamp.format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")) +") is no longer available or is full. Please select another slot.");
                return "redirect:/admin/dashboard#referrals"; // Or a more specific redirect to allow re-selection
            }


            ServiceAppointment newServiceAppointment = new ServiceAppointment();
            newServiceAppointment.setPatient(patient);
            newServiceAppointment.setServices(servicesToBook);
            newServiceAppointment.setAppointmentDate(serviceStartTimestamp);
            newServiceAppointment.setStatus("Confirmed"); // Or "Pending" based on clinic policy for admin bookings
            newServiceAppointment.setOriginatingConsultationId(originatingConsultationId);
            // if (assignedStaffUserId != null) {
            //    User staff = userService.getUserById(assignedStaffUserId); // Fetch staff user
            //    newServiceAppointment.setAssignedStaff(staff);
            // }

            serviceAppointmentService.createServiceAppointment(newServiceAppointment);

            // Update original consultation status
            consultation.setInternalReferralStatus("Services Booked by Admin");
            consultation.setRequiresServiceBookingFollowUp(false);
            appointmentRepository.save(consultation);

            // Notify patient
            try {
                String serviceNames = servicesToBook.stream()
                    .map(com.clinic.appointment_system.model.Service::getName)
                    .collect(Collectors.joining(", "));
                String subject = "Your Service Appointment has been Booked";
                String text = "Dear " + patient.getFirstName() + ",\n\n" +
                              "Following your doctor's recommendation, our admin team has booked the following service(s) for you:\n" +
                              serviceNames + "\n\n" +
                              "Date & Time: " + serviceStartTimestamp.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a")) + "\n" +
                              "Status: Confirmed\n\n" +
                              "If you have any questions, please contact the clinic.\nThank you.";
                emailService.sendEmail(patient.getEmail(), subject, text);
            } catch (Exception e) {
                System.err.println("Failed to send service booking confirmation email to patient: " + e.getMessage());
            }


            redirectAttributes.addFlashAttribute("successMessage", "Service(s) successfully booked for patient " + patient.getFirstName() + " and consultation ID " + originatingConsultationId + " updated.");

        } catch (EntityNotFoundException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred during direct service booking: " + e.getMessage());
            e.printStackTrace();
        }
        return "redirect:/admin/dashboard#referrals";
    }
    
    @PostMapping("/admin/referrals/{appointmentId}/update-status")
    public String updateReferralStatus(@PathVariable Long appointmentId,
                                       @RequestParam String status, // The new status from the form
                                       Authentication authentication,
                                       RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userService.findByEmail(authentication.getName())
                                   .orElseThrow(() -> new IllegalStateException("Current admin/staff user not found for status update."));
            adminService.updateInternalReferralStatus(appointmentId, status, currentUser);
            redirectAttributes.addFlashAttribute("successMessage", "Referral status for Appointment ID " + appointmentId + " updated to '" + status + "'.");
        } catch (EntityNotFoundException enfe) {
             redirectAttributes.addFlashAttribute("errorMessage", enfe.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating referral status: " + e.getMessage());
            e.printStackTrace(); // For debugging
        }
        return "redirect:/admin/dashboard#referrals"; // Ensure this tab anchor exists
    }
    
    

    // --- New Endpoints for Admin Referral Letter Handling ---
    @GetMapping("/admin/referral/{referralId}/letter/download")
    public ResponseEntity<byte[]> adminDownloadReferralLetter(@PathVariable Long referralId, Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            // Ensure the authenticated user is an admin
            User currentUser = userService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new AccessDeniedException("Admin user not found."));
            if (!"ADMIN".equals(currentUser.getRole())) {
                throw new AccessDeniedException("User is not authorized to perform this action.");
            }

            Referral referral = referralService.getReferralById(referralId);
            if (referral == null) {
                throw new EntityNotFoundException("Referral not found with ID: " + referralId);
            }

            // Admins can download any external referral letter
            if (referral.getReferralType() != ReferralType.EXTERNAL) {
                 throw new IllegalArgumentException("Referral letters can only be generated for EXTERNAL referrals.");
            }

            byte[] pdfBytes = pdfGenerationService.generateReferralLetterPdf(referral);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            String filename = "Referral_Letter_" + referral.getPatient().getLastName() + "_" + referral.getReferralId() + ".pdf";
            headers.setContentDispositionFormData("attachment", filename);
            headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");
            return ResponseEntity.ok().headers(headers).body(pdfBytes);

        } catch (DocumentException | IOException e) {
            e.printStackTrace();
            // Consider returning an error response instead of throwing RuntimeException for API-like behavior
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(("Error generating PDF: " + e.getMessage()).getBytes());
        } catch (EntityNotFoundException | AccessDeniedException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage().getBytes());
        }
    }

    @PostMapping("/admin/referral/{referralId}/letter/email")
    public String adminEmailReferralLetter(@PathVariable Long referralId,
                                      @RequestParam String recipientEmail,
                                      Authentication authentication,
                                      RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new AccessDeniedException("Admin user not found."));
            if (!"ADMIN".equals(currentUser.getRole())) {
                throw new AccessDeniedException("User is not authorized to perform this action.");
            }

            Referral referral = referralService.getReferralById(referralId);
            if (referral == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Referral not found.");
                return "redirect:/admin/dashboard#doctor-referrals";
            }

            if (referral.getReferralType() != ReferralType.EXTERNAL) {
                redirectAttributes.addFlashAttribute("errorMessage", "Referral letters can only be emailed for EXTERNAL referrals.");
                return "redirect:/admin/dashboard#doctor-referrals";
            }

            byte[] pdfBytes = pdfGenerationService.generateReferralLetterPdf(referral);
            String filename = "Referral_Letter_" + referral.getPatient().getLastName() + "_" + referral.getReferralId() + ".pdf";
            
            String subject = "Medical Referral Letter for " + referral.getPatient().getFirstName() + " " + referral.getPatient().getLastName();
            String emailBody = "<p>Dear Recipient,</p>" +
                               "<p>Please find attached the medical referral letter for patient: <strong>" + referral.getPatient().getFirstName() + " " + referral.getPatient().getLastName() + "</strong>.</p>" +
                               "<p>This referral is from Dr. " + referral.getReferringDoctor().getFirstName() + " " + referral.getReferringDoctor().getLastName() + ".</p>" + // Use referring doctor from the referral
                               "<p>If you have any questions, please contact our clinic.</p>" +
                               "<p>Sincerely,<br/>Our Clinic</p>";

            emailService.sendEmailWithAttachment(recipientEmail, subject, emailBody, pdfBytes, filename, "application/pdf");
            
            referralService.markReferralLetterSent(referralId); 

            redirectAttributes.addFlashAttribute("successMessage", "Referral letter successfully emailed to " + recipientEmail);

        } catch (DocumentException | IOException e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error generating or sending PDF: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred: " + e.getMessage());
        }
        return "redirect:/admin/dashboard#doctor-referrals"; 
    }
    
 // --- NEW: Endpoint for Marking Appointment as No Show ---
    @PostMapping("/admin/appointments/no-show/{id}")
    public String markAppointmentNoShow(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appointmentService.markAppointmentNoShow(id);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment ID " + id + " marked as No Show.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error marking appointment ID " + id + " as No Show: " + e.getMessage());
        }
        return "redirect:/admin/dashboard#appointments";
    }

    // --- NEW: Endpoint for Marking Service Appointment as No Show ---
     @PostMapping("/admin/service-appointments/no-show/{id}")
    public String markServiceAppointmentNoShow(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            serviceAppointmentService.markAppointmentNoShow(id);
            redirectAttributes.addFlashAttribute("successMessage", "Service Appointment ID " + id + " marked as No Show.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error marking service appointment ID " + id + " as No Show: " + e.getMessage());
        }
        return "redirect:/admin/dashboard#booked-services";
    }


    // ============================
    // == API Endpoints for AJAX ==
    // ============================

    // --- API for Dynamic Appointment Filtering (Returns DTOs) ---
    @GetMapping("/admin/api/appointments/filter")
    @ResponseBody // Ensures JSON response
    public List<AdminAppointmentDTO> getFilteredAppointmentsApi( // <-- Return DTO List
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "doctorId", required = false) Long doctorId,
            @RequestParam(value = "status", required = false) String status) {

        System.out.println("API: Filtering appointments - Start: " + startDate + ", End: " + endDate + ", Doctor: " + doctorId + ", Status: " + status); // Debug log

        LocalDateTime startDateTime = (startDate != null) ? startDate.atStartOfDay() : null;
        // End of day inclusive: Use end date's start of *next* day and subtract one nano
        LocalDateTime endDateTime = (endDate != null) ? endDate.plusDays(1).atStartOfDay().minusNanos(1) : null;

        // Fetch Entities from service
        List<Appointment> filteredAppointments = adminService.getAppointmentsWithFilters(startDateTime, endDateTime, doctorId, status);

        // Map to DTOs before returning
        List<AdminAppointmentDTO> appointmentDTOs = filteredAppointments.stream()
                                                    .map(AdminAppointmentDTO::new)
                                                    .collect(Collectors.toList());

        System.out.println("API: Found and mapped " + appointmentDTOs.size() + " appointments."); // Debug log
        return appointmentDTOs; // <-- Return DTO List
    }
    
    

    // --- API for Dynamic Service Appointment Filtering & Sorting (Returns DTOs) ---
    @GetMapping("/admin/api/service-appointments/filter")
    @ResponseBody // Ensures JSON response
    public List<ServiceAppointmentDTO> getFilteredServiceAppointmentsApi( // <-- Return DTO List
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "newest") String sort) {

         System.out.println("API: Filtering service appointments - Service: " + serviceId + ", Status: " + status + ", Sort: " + sort); // Debug log

        // ** Call the (now implemented) service method that returns DTOs **
         List<ServiceAppointmentDTO> results = serviceAppointmentService.findFilteredAndSorted(serviceId, status, sort);

         System.out.println("API: Found " + results.size() + " service appointments."); // Debug log
         return results; // <-- Return DTO List
    }

    // --- APIs for Analytics Charts (Existing - can remain as is) ---
    // These methods calculate data and return Maps, which is fine.
    // They might internally fetch full entities for calculations.
    @GetMapping("/admin/api/appointment-status")
    @ResponseBody
    public Map<String, Object> getAppointmentStatusData() {
        List<Appointment> allAppointments = adminService.getAllAppointments(); // Fetch full entities for calculation
        Map<String, Object> response = new HashMap<>();
        
        // Define all relevant statuses, including new ones
        List<String> labels = List.of("Pending", "Confirmed", "Done", "Cancelled", "Missed", "No Show"); 
        Map<String, Integer> counts = new HashMap<>();
        labels.forEach(label -> counts.put(label, 0)); // Initialize counts for all labels

        allAppointments.forEach(a -> {
            if (a.getStatus() != null) {
                counts.merge(a.getStatus(), 1, Integer::sum);
            }
        });

        response.put("labels", labels);
        response.put("data", labels.stream().map(l -> counts.getOrDefault(l, 0)).collect(Collectors.toList()));
        return response;
    }

    @GetMapping("/admin/api/appointments-per-day")
    @ResponseBody
    public Map<String, Object> getAppointmentsPerDay() {
        List<Appointment> allAppointments = adminService.getAllAppointments(); // Fetch full entities
        Map<String, Integer> appointmentsPerDay = getAppointmentsPerDay(allAppointments); // Helper uses entities

        Map<String, Object> response = new HashMap<>();
        // Ensure labels (days) are consistently ordered for the chart
        List<String> sortedDays = List.of("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun");
        response.put("labels", sortedDays);
        response.put("data", sortedDays.stream().map(day -> appointmentsPerDay.getOrDefault(day, 0)).collect(Collectors.toList()));
        return response;
    }

    @GetMapping("/admin/api/doctor-workload")
    @ResponseBody
    public Map<String, Object> getDoctorWorkloadData() {
         List<Appointment> allAppointments = adminService.getAllAppointments(); // Fetch full entities
         Map<String, Integer> doctorWorkload = getDoctorWorkload(allAppointments); // Helper uses entities

         Map<String, Object> response = new HashMap<>();
         // Sort doctors by name for consistent chart order
         List<String> sortedDoctorNames = new ArrayList<>(doctorWorkload.keySet());
         sortedDoctorNames.sort(String.CASE_INSENSITIVE_ORDER);

         response.put("labels", sortedDoctorNames);
         response.put("data", sortedDoctorNames.stream().map(name -> doctorWorkload.getOrDefault(name, 0)).collect(Collectors.toList()));
         return response;
    }

    @GetMapping("/admin/api/service-popularity")
    @ResponseBody
    public Map<String, Object> getServicePopularityData() {
         // Fetch all DTOs - cleaner than fetching full service entities just for name/count
         List<ServiceAppointmentDTO> allServiceAppointments = serviceAppointmentService.getAllServiceAppointments();
         Map<String, Integer> servicePopularity = new HashMap<>();

         // Group by service name from DTOs
         for (ServiceAppointmentDTO dto : allServiceAppointments) {
            if (dto != null && dto.getServiceName() != null) {
                 servicePopularity.merge(dto.getServiceName(), 1, Integer::sum);
            }
         }

        Map<String, Object> response = new HashMap<>();
        // Sort services by name
        List<String> sortedServiceNames = new ArrayList<>(servicePopularity.keySet());
        sortedServiceNames.sort(String.CASE_INSENSITIVE_ORDER);

        response.put("labels", sortedServiceNames);
        response.put("data", sortedServiceNames.stream().map(name -> servicePopularity.getOrDefault(name, 0)).collect(Collectors.toList()));
        return response;
    }


    // ================================
    // == Action Handling Methods    ==
    // ================================
    // These methods handle actions and redirect, no DTO mapping needed for return types.

    @PostMapping("/admin/confirm/{id}") // Changed to POST for state change
    public String confirmAppointment(@PathVariable Long id) {
        adminService.confirmAppointment(id);
        // TODO: Add RedirectAttributes for success/error messages
        return "redirect:/admin/dashboard#appointments"; // Redirect to the appointments tab
    }

    @PostMapping("/admin/cancel/{id}") // Changed to POST for state change
    public String cancelAppointment(@PathVariable Long id) {
        adminService.cancelAppointment(id);
        // TODO: Add RedirectAttributes for success/error messages
        return "redirect:/admin/dashboard#appointments";
    }

    @PostMapping("/admin/done/{id}") // Changed to POST for state change
    public String markAppointmentDone(@PathVariable Long id) {
        adminService.markAppointmentDone(id);
        // TODO: Add RedirectAttributes for success/error messages
        return "redirect:/admin/dashboard#appointments";
    }

     @PostMapping("/admin/service-appointments/confirm/{id}") // Changed to POST
    public String confirmServiceAppointment(@PathVariable Long id) {
        serviceAppointmentService.confirmAppointment(id);
        // TODO: Add RedirectAttributes
        return "redirect:/admin/dashboard#booked-services"; // Redirect to booked services tab
    }

    @PostMapping("/admin/service-appointments/cancel/{id}") // Changed to POST
    public String cancelServiceAppointment(@PathVariable Long id) {
        serviceAppointmentService.cancelAppointment(id);
        // TODO: Add RedirectAttributes
        return "redirect:/admin/dashboard#booked-services";
    }

    @PostMapping("/admin/service-appointments/done/{id}") // Changed to POST
    public String markServiceAppointmentDone(@PathVariable Long id) {
        serviceAppointmentService.markAppointmentDone(id);
        // TODO: Add RedirectAttributes
        return "redirect:/admin/dashboard#booked-services";
    }

    // --- User/Service/Settings Management Routes ---
    // (Forms submit data, methods redirect - no DTOs needed for return values)
    
    @GetMapping("/admin/add-staff")
    public String showAddStaffForm(Model model) {
        model.addAttribute("staffUser", new User()); // Form binds to User for name, email
        return "add-staff"; 
    }

    @PostMapping("/admin/add-staff")
    public String addStaff(@Valid @ModelAttribute("staffUser") User staffUserForm, // User object from form
                           BindingResult bindingResult,
                           @RequestParam("password") String password,
                           HttpServletRequest request,
                           RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) { // Errors on User object (firstName, lastName, email)
            // model.addAttribute("staffUser", staffUserForm); // Thymeleaf does this
            return "add-staff";
        }

        boolean success = adminService.addStaff(staffUserForm, password, bindingResult, request);

        if (!success) {
            // Errors (like email exists) would be in bindingResult
            // No need to manually add staffUserForm to model, @ModelAttribute does it on error return
            if(!bindingResult.hasErrors()){ // If service returned false without adding to bindingResult
                 redirectAttributes.addFlashAttribute("errorMessageGlobal", "Failed to add staff. An unexpected error occurred.");
            }
            // If bindingResult has errors (e.g. email.exists), they will be shown by Thymeleaf
            return "add-staff";
        }
        
        redirectAttributes.addFlashAttribute("successMessage", "Staff member added successfully. Verification email sent.");
        return "redirect:/admin/dashboard#personnel";
    }

    // Endpoint for Admin to assign staff to a service appointment
    @PostMapping("/admin/service-appointments/{appointmentId}/assign-staff")
    public String assignStaffToServiceAppointment(
            @PathVariable Long appointmentId,
            @RequestParam("assignedStaffUserId") Long staffUserId,
            RedirectAttributes redirectAttributes) {
        try {
            serviceAppointmentService.assignStaffToServiceAppointment(appointmentId, staffUserId);
            redirectAttributes.addFlashAttribute("successMessage", "Staff assigned successfully to service appointment ID: " + appointmentId);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessageGlobal", "Error assigning staff: " + e.getMessage());
        }
        return "redirect:/admin/dashboard#booked-services";
    }

    @GetMapping("/admin/add-doctor")
    public String showAddDoctorForm(Model model) {
        model.addAttribute("doctor", new Doctor()); // Form needs entity for binding
        return "add-doctor";
    }

    @PostMapping("/admin/add-doctor")
    public String addDoctor(@Valid @ModelAttribute Doctor doctor, // Doctor specific details
                            @RequestParam("password") String password, // Password from form
                            // Assuming email is part of the Doctor object or a separate form field
                            // If email is also on a general user form part, you might bind it to a User object too
                            BindingResult bindingResult, // For the Doctor object
                            HttpServletRequest request,
                            Model model, // Keep Model for returning to form with errors
                            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) { // Errors in Doctor object validation
            model.addAttribute("doctor", doctor); // Add doctor back to repopulate
            // If password or other user-specific fields were separate, add them too
            return "add-doctor";
        }

        // Create a User object to pass to the service.
        // The service will then use this to create the User entity.
        User userDetailsForDoctor = new User();
        userDetailsForDoctor.setEmail(doctor.getEmail()); // Assuming Doctor entity has getEmail()
        userDetailsForDoctor.setFirstName(doctor.getFirstName()); // Assuming Doctor entity has these
        userDetailsForDoctor.setLastName(doctor.getLastName());
        // The service will handle setting the role, encoding password, token, etc.

        // Now call the service with the correct arguments
        boolean success = adminService.addDoctor(doctor, userDetailsForDoctor, password, bindingResult, request);

        if (!success) {
            model.addAttribute("doctor", doctor); // Keep form data for Doctor
            // If bindingResult has errors added by the service (e.g., email exists),
            // they will be available to Thymeleaf.
            // Add a generic error message if no specific errors are in bindingResult
            if (!bindingResult.hasErrors()) {
                model.addAttribute("errorMessage", "Failed to add doctor. Please check details or logs.");
            }
            return "add-doctor"; // Return to form view on error
        }

        redirectAttributes.addFlashAttribute("successMessage", "Doctor added successfully. Verification email sent.");
        return "redirect:/admin/dashboard#doctors";
    }

    @GetMapping("/admin/add-admin")
    public String showAddAdminForm(Model model) {
        model.addAttribute("user", new User()); // Form needs entity for binding
        return "add-admin";
    }

    @PostMapping("/admin/add-admin")
    public String addAdmin(@Valid @ModelAttribute User user, BindingResult bindingResult, Model model) {
         if (bindingResult.hasErrors()) {
              model.addAttribute("user", user); // Keep form data
              return "add-admin"; // Return to form on error
         }

         if (!adminService.addAdmin(user, bindingResult)) { // Assumes service adds validation errors if needed
            model.addAttribute("user", user); // Keep form data
             model.addAttribute("errorMessage", "Failed to add admin. Check email uniqueness or logs.");
            return "add-admin"; // Return to form on error
        }
        // TODO: Add success message via RedirectAttributes
        return "redirect:/admin/dashboard#admins"; // Redirect to dashboard, admins tab
    }

    @PostMapping("/admin/services/add")
    public String addService(@Valid @ModelAttribute com.clinic.appointment_system.model.Service service, BindingResult result, RedirectAttributes redirectAttributes, Model model) {
        if (result.hasErrors()) {
            // If you want to return to the form with errors, you need to repopulate the model for the dashboard
            // This is complex. A dedicated "add service page" or using flash attributes for errors is better.
            // For simplicity with current structure, redirect with error query param.
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.service", result);
            redirectAttributes.addFlashAttribute("service", service); // Send back the object with its current values
            redirectAttributes.addFlashAttribute("serviceAddError", "Error adding service. Please check the fields.");
            return "redirect:/admin/dashboard#services"; 
        }
        // The isAvailable field will be true by default from the model if not explicitly set in a form.
        // If you add a checkbox in the "Add New Service" form for isAvailable, it will be bound.
        serviceService.saveService(service);
        redirectAttributes.addFlashAttribute("serviceSuccessMessage", "Service '" + service.getName() + "' added successfully.");
        return "redirect:/admin/dashboard#services";
    }
    
 // Endpoint to toggle service availability
    @PostMapping("/admin/services/toggle-availability/{id}")
    public String toggleServiceAvailability(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            com.clinic.appointment_system.model.Service updatedService = serviceService.toggleServiceAvailability(id);
            String status = updatedService.isAvailable() ? "available" : "unavailable";
            redirectAttributes.addFlashAttribute("serviceSuccessMessage", 
                "Service '" + updatedService.getName() + "' is now " + status + ".");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("serviceErrorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard#services";
    }

    // Use POST/DELETE for delete actions
    @PostMapping("/admin/services/delete/{id}")
    public String deleteService(@PathVariable Long id, RedirectAttributes redirectAttributes) { // Added RedirectAttributes
        try {
            // Optional: Add check if service is part of any appointments before deleting
            serviceService.deleteService(id);
            redirectAttributes.addFlashAttribute("serviceSuccessMessage", "Service (ID: " + id + ") deleted successfully.");
        } catch (Exception e) {
            // Catch specific exceptions like DataIntegrityViolationException if needed
            redirectAttributes.addFlashAttribute("serviceErrorMessage", "Could not delete service (ID: " + id + "). It might be in use or an error occurred.");
        }
        return "redirect:/admin/dashboard#services";
    }


     @PostMapping("/admin/settings/save")
    public String saveClinicSettings(@RequestParam("ids") List<Long> ids,
                                     @RequestParam("days") List<String> days,
                                     @RequestParam("openingTimes") List<String> openingTimes,
                                     @RequestParam("closingTimes") List<String> closingTimes) {
        // This logic seems okay, assuming the adminService method handles parsing/saving
        adminService.saveClinicSettings(ids, days, openingTimes, closingTimes);
         // TODO: Use RedirectAttributes
        return "redirect:/admin/dashboard#settings";
    }


    // ========================================
    // == Helper Methods for Analytics Data ==
    // ========================================
    // (These are used by the API endpoints above, keep them - they operate on Entities)

    private Map<String, Integer> getAppointmentsPerDay(List<Appointment> appointments) {
        Map<String, Integer> appointmentsPerDay = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE"); // Mon, Tue etc.

        // Initialize map for all days using standard abbreviations
        List.of("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach(day -> appointmentsPerDay.put(day, 0));

        for (Appointment appointment : appointments) {
            if (appointment != null && appointment.getAppointmentDate() != null) {
                String dayOfWeek = appointment.getAppointmentDate().format(formatter);
                appointmentsPerDay.merge(dayOfWeek, 1, Integer::sum);
            }
        }
        return appointmentsPerDay;
    }

    private Map<String, Integer> getDoctorWorkload(List<Appointment> appointments) {
        Map<String, Integer> doctorWorkload = new HashMap<>();
        for (Appointment appointment : appointments) {
            if (appointment != null && appointment.getDoctor() != null) {
                // Use a consistent identifier
                String doctorName = "Dr. " + appointment.getDoctor().getLastName(); // Example
                doctorWorkload.merge(doctorName, 1, Integer::sum);
            }
        }
        return doctorWorkload;
    }

    private double calculateCompletionRate(List<Appointment> appointments) {
        if (appointments == null || appointments.isEmpty()) {
            return 0.0;
        }
        long totalAppointments = appointments.size();
        long completedAppointments = appointments.stream()
            .filter(a -> a != null && "Done".equalsIgnoreCase(a.getStatus()))
            .count();

        return (totalAppointments == 0) ? 0.0 : ((double) completedAppointments / totalAppointments) * 100.0;
    }
    
    @GetMapping("/admin/staff/{staffId}/services")
    public String showManageStaffServicesForm(@PathVariable Long staffId, Model model, RedirectAttributes redirectAttributes) {
        Optional<Staff> staffOpt = staffRepository.findById(staffId);
        if (staffOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessageGlobal", "Staff member not found.");
            return "redirect:/admin/dashboard#personnel";
        }
        Staff staff = staffOpt.get();
        List<com.clinic.appointment_system.model.Service> allServices = serviceRepository.findAll();

        model.addAttribute("staff", staff);
        model.addAttribute("userAccount", staff.getUserAccount()); // For display
        model.addAttribute("allServices", allServices);
        model.addAttribute("assignedServiceIds", staff.getQualifiedServices().stream().map(com.clinic.appointment_system.model.Service::getId).collect(Collectors.toSet()));
        return "admin-manage-staff-services"; // Create this new Thymeleaf template
    }

    @PostMapping("/admin/staff/{staffId}/services")
    public String updateStaffServices(@PathVariable Long staffId,
                                      @RequestParam(name = "serviceIds", required = false) Set<Long> serviceIds,
                                      RedirectAttributes redirectAttributes) {
        try {
            staffService.updateQualifiedServices(staffId, serviceIds == null ? new HashSet<>() : serviceIds);
            redirectAttributes.addFlashAttribute("successMessage", "Staff's qualified services updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessageGlobal", "Error updating staff services: " + e.getMessage());
        }
        return "redirect:/admin/staff/" + staffId + "/services";
    }

    // Removed: getServicePopularity(List<Service> services) - Replaced logic in API endpoint using DTOs

    // NOTE: Old filtering routes are assumed removed as they were commented out.
}