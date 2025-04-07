package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.DoctorAvailability;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.DoctorAvailabilityRepository;
import com.clinic.appointment_system.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
public class DoctorService {

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private DoctorAvailabilityRepository availabilityRepository;

    @Autowired
    private UserService userService;
    
    public void saveDoctorOffDay(Long doctorId, LocalDateTime date) {
        Doctor doctor = getDoctorById(doctorId);
        if (doctor != null) {
            DoctorAvailability offDay = new DoctorAvailability();
            offDay.setDoctor(doctor);
            offDay.setStartTimestamp(date.with(LocalTime.MIN));
            offDay.setEndTimestamp(date.with(LocalTime.MAX));
            offDay.setOffDay(true);
            availabilityRepository.save(offDay);
        }
    }

    public List<DoctorAvailability> getDoctorOffDays(Long doctorId) {
        return availabilityRepository.findByDoctorDoctorIdAndIsOffDay(doctorId, true);
    }


    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }

    public void saveDoctor(Doctor doctor) {
        doctorRepository.save(doctor);
    }

    public List<Doctor> getDoctorsBySpecialization(String specialization) {
        return doctorRepository.findBySpecialization(specialization);
    }

    public List<DoctorAvailability> getDoctorAvailability(Long doctorId) {
        return availabilityRepository.findByDoctorDoctorId(doctorId);
    }

    public void saveDoctorAvailability(DoctorAvailability availability) {
        availabilityRepository.save(availability);
    }


    public List<DoctorAvailability> getDoctorAvailableSlots(Long doctorId, LocalDateTime start, LocalDateTime end) {
        return availabilityRepository.findByStartTimestampBetween(start, end);
    }


    public Doctor findDoctorByEmail(String email) {
        Optional<User> user = userService.findByEmail(email);

        if (user.isEmpty() || !user.get().getRole().equals("DOCTOR")) {
            return null;
        }

        return doctorRepository.findById(user.get().getRelatedId()).orElse(null);
    }

    public List<DoctorAvailability> getDoctorAvailableSlots(Long doctorId) {
        return availabilityRepository.findByDoctorDoctorId(doctorId);
    }

    public Doctor getDoctorById(Long doctorId) {
        Optional<Doctor> doctorOptional = doctorRepository.findById(doctorId);
        return doctorOptional.orElse(null);
    }


}