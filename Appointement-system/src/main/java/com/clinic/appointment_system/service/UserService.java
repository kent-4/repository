package com.clinic.appointment_system.service;

import com.clinic.appointment_system.config.PasswordEncoderConfig;
import com.clinic.appointment_system.model.User;
import com.clinic.appointment_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils; // Import StringUtils
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors; // Import Collectors

@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoderConfig passwordEncoder;

    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoderConfig passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Saves a user, encoding the password before persisting.
     *
     * @param user The User object to save.
     * @return The saved User object.
     */
    @Transactional
    public User saveUser(User user) {
        // Validate password before encoding
        if (StringUtils.hasText(user.getPassword())) {
            // Check if the password is already encoded
            if (!user.getPassword().startsWith("$2a$")) {
                user.setPassword(passwordEncoder.encode(user.getPassword()));
            }
        } else {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        return userRepository.save(user);
    }

    /**
     * Finds a user by their email address.
     *
     * @param email The email address of the user to find.
     * @return An Optional containing the User, or an empty Optional if not found.
     */
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    /**
     * Finds a user by their reset token.
     *
     * @param resetToken The reset token to search for.
     * @return An Optional containing the User, or an empty Optional if not found.
     */
    public Optional<User> findByResetToken(String resetToken) {
        return userRepository.findByResetToken(resetToken);
    }

    /**
     * Retrieves all users from the database.
     *
     * @return A List of all User objects.
     */
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Retrieves all users with the role "ADMIN".
     *
     * @return A List of all admin User objects.
     */
    public List<User> findAllAdmins() {
        return userRepository.findAllByRole("ADMIN");
    }

    /**
     * Loads a user by their email address for Spring Security authentication.
     *
     * @param email The email address of the user to load.
     * @return A UserDetails object representing the loaded user.
     * @throws UsernameNotFoundException If the user is not found or not enabled.
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalizedEmail = email.trim().toLowerCase(); // Normalize email
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        if (!user.isEnabled()) {
            throw new UsernameNotFoundException("User is not verified. Please check your email for verification.");
        }

        List<GrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
                .stream()
                .collect(Collectors.toList()); // Use stream and collect

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                authorities
        );
    }

    /**
     * Retrieves a user by their unique ID.
     *
     * @param userId The ID of the user to retrieve.
     * @return The User object with the given ID, or null if not found.
     */
    public User getUserById(Long userId) {
        return userRepository.findById(userId).orElse(null);
    }
}