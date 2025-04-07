package com.clinic.appointment_system.repository;

import com.clinic.appointment_system.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    //  Removed Optional<User> findByUsername(String username);

    Optional<User> findByResetToken(String resetToken);

    List<User> findAllByRole(String role);

    Optional<User> findByEmail(String email);
}