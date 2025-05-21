package com.clinic.appointment_system.config;

import com.clinic.appointment_system.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod; // For more specific API endpoint security
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer; // For newer CSRF disabling
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher; // For specific request matchers

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    // Define role constants for clarity and to avoid typos
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_DOCTOR = "DOCTOR";
    public static final String ROLE_STAFF = "STAFF";

    public SecurityConfig(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authenticationProvider(authenticationProvider()) // Register the authentication provider
            .authorizeHttpRequests(authorize -> authorize
                // Publicly accessible paths (Static resources, general pages, auth, setup, public APIs)
                .requestMatchers(
                    AntPathRequestMatcher.antMatcher("/"),
                    AntPathRequestMatcher.antMatcher("/css/**"),
                    AntPathRequestMatcher.antMatcher("/js/**"),
                    AntPathRequestMatcher.antMatcher("/images/**"),
                    AntPathRequestMatcher.antMatcher("/favicon.ico"),
                    AntPathRequestMatcher.antMatcher("/login"),
                    AntPathRequestMatcher.antMatcher("/signup/**"), // Assuming this is public signup, if any
                    AntPathRequestMatcher.antMatcher("/setup/**"), // Initial system setup
                    AntPathRequestMatcher.antMatcher("/setup"),    // Initial system setup
                    AntPathRequestMatcher.antMatcher("/error"),
                    AntPathRequestMatcher.antMatcher("/book-appointment"),
                    AntPathRequestMatcher.antMatcher("/book-service"),
                    AntPathRequestMatcher.antMatcher("/booking-confirmation"),
                    AntPathRequestMatcher.antMatcher("/request-transaction-report"),
                    AntPathRequestMatcher.antMatcher("/send-transaction-report"),
                    AntPathRequestMatcher.antMatcher("/verify-admin"), // Verification endpoints
                    AntPathRequestMatcher.antMatcher("/verify-doctor"),
                    AntPathRequestMatcher.antMatcher("/verify-staff"),
                    AntPathRequestMatcher.antMatcher("/reset-password/**") // Password reset flow
                ).permitAll()
                // Public API Endpoints (adjust GET/POST as needed)
                .requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.GET, "/api/doctors/**")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.GET, "/api/services/**")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.GET, "/api/patients")).permitAll() // Assuming GET is public
                // Role-specific paths
                .requestMatchers(AntPathRequestMatcher.antMatcher("/admin/**")).hasRole(ROLE_ADMIN)
                .requestMatchers(AntPathRequestMatcher.antMatcher("/doctor/**"), 
                                 AntPathRequestMatcher.antMatcher("/doctor/service-appointment/**/result")).hasRole(ROLE_DOCTOR)
                .requestMatchers(AntPathRequestMatcher.antMatcher("/staff/**"),
                                 AntPathRequestMatcher.antMatcher("/staff/service-appointment/**/result")).hasRole(ROLE_STAFF)
                // Any other request must be authenticated
                .anyRequest().authenticated()
            )
            .formLogin(formLogin -> formLogin
                .loginPage("/login")
                .usernameParameter("email") // Ensure this matches your login form's email input name
                .successHandler(customAuthenticationSuccessHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout") // Redirect to login page with a logout message
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .sessionManagement(session -> session
                .sessionFixation().migrateSession() // Good practice for security
                .invalidSessionUrl("/login?invalid-session=true")
                .maximumSessions(10) // Max sessions per user
                .expiredUrl("/login?session-expired=true")
            )
            .csrf(csrf -> csrf
                // Disable CSRF for setup endpoints if they are meant to be called programmatically without a UI form
                // Or ensure CSRF tokens are correctly handled if these are form submissions.
                .ignoringRequestMatchers(
                    AntPathRequestMatcher.antMatcher("/setup/**"),
                    AntPathRequestMatcher.antMatcher("/setup")
                    // Consider if any API endpoints need CSRF disabled (e.g., if used by non-browser clients)
                    // For APIs used by your JS frontend, CSRF should generally be enabled and handled.
                )
                // For a more modern way to disable CSRF if truly needed (Spring Security 6.1+):
                // .csrf(AbstractHttpConfigurer::disable) // Uncomment to disable CSRF globally - NOT RECOMMENDED unless understood
            );

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler customAuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            String redirectURL = "/"; // Default for authenticated users with no specific role handler

            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_" + ROLE_ADMIN));
            boolean isDoctor = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_" + ROLE_DOCTOR));
            boolean isStaff = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_" + ROLE_STAFF));

            if (isAdmin) {
                redirectURL = "/admin/dashboard";
            } else if (isDoctor) {
                redirectURL = "/doctor/dashboard";
            } else if (isStaff) {
                redirectURL = "/staff/dashboard";
            }
            // Note: If a user has multiple roles (e.g. Admin and Doctor), the first match will dictate redirect.
            // Order of checks in `if-else if` matters if roles are not mutually exclusive for dashboards.

            response.sendRedirect(request.getContextPath() + redirectURL);
        };
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        // Required for Spring Security to correctly manage session lifecycle events,
        // especially important for features like maximumSessions.
        return new HttpSessionEventPublisher();
    }
}