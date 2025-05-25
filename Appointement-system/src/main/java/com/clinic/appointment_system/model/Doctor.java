package com.clinic.appointment_system.model;

import java.util.List;
import java.util.ArrayList; // Import ArrayList

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long doctorId;

    private String firstName;
    private String lastName;
    private String specialization;

    @Column(unique = true) // Ensure email is unique
    private String email;
    
    private String licenseNumber;

    // Existing availability (primarily for off-days now)
    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<DoctorAvailability> availability = new ArrayList<>(); // Initialize

    // New: Relationship to recurring schedule rules
    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<DoctorScheduleRule> scheduleRules = new ArrayList<>(); // Initialize

    private Double consultationFee;

    // Getters and Setters are handled by @Data annotation
    // Lombok will generate:
    // getDoctorId(), setDoctorId(Long)
    // getFirstName(), setFirstName(String)
    // getLastName(), setLastName(String)
    // getSpecialization(), setSpecialization(String)
    // getEmail(), setEmail(String)
    // getAvailability(), setAvailability(List<DoctorAvailability>)
    // getScheduleRules(), setScheduleRules(List<DoctorScheduleRule>) // New getter/setter
    // getConsultationFee(), setConsultationFee(Double)

    // Utility method to add a rule (maintains bi-directional link) - Optional but helpful
    public void addScheduleRule(DoctorScheduleRule rule) {
        scheduleRules.add(rule);
        rule.setDoctor(this);
    }

    // Utility method to remove a rule - Optional
    public void removeScheduleRule(DoctorScheduleRule rule) {
        scheduleRules.remove(rule);
        rule.setDoctor(null);
    }

     // Utility method to add availability (maintains bi-directional link) - Optional but helpful
    public void addAvailability(DoctorAvailability avail) {
        availability.add(avail);
        avail.setDoctor(this);
    }

    // Utility method to remove availability - Optional
    public void removeAvailability(DoctorAvailability avail) {
        availability.remove(avail);
        avail.setDoctor(null);
    }
}