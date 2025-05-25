package com.clinic.appointment_system.config;

import com.clinic.appointment_system.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod; // For more specific API endpoint security
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
// import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer; // For newer CSRF disabling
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
                    AntPathRequestMatcher.antMatcher("/images/**"), // Ensure your logo path is covered if it's in /images
                    AntPathRequestMatcher.antMatcher("/favicon.ico"),
                    AntPathRequestMatcher.antMatcher("/login"),
                    AntPathRequestMatcher.antMatcher("/signup/**"),
                    AntPathRequestMatcher.antMatcher("/setup/**"),
                    AntPathRequestMatcher.antMatcher("/setup"),
                    AntPathRequestMatcher.antMatcher("/error"),
                    AntPathRequestMatcher.antMatcher("/book-appointment"),
                    AntPathRequestMatcher.antMatcher("/book-service"),
                    AntPathRequestMatcher.antMatcher("/booking-confirmation"),
                    AntPathRequestMatcher.antMatcher("/request-transaction-report"),
                    AntPathRequestMatcher.antMatcher("/send-transaction-report"),
                    AntPathRequestMatcher.antMatcher("/verify-admin"),
                    AntPathRequestMatcher.antMatcher("/verify-doctor"),
                    AntPathRequestMatcher.antMatcher("/verify-staff"),
                    AntPathRequestMatcher.antMatcher("/reset-password/**")
                ).permitAll()
                // Public API Endpoints
                .requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.GET, "/api/doctors/**")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.GET, "/api/services/**")).permitAll()
                // MODIFIED: Make all GET requests under /api/patient/ public
                .requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.GET, "/api/patient/**")).permitAll()
                // ADDED: Make GET requests to /api/patients (plural) public
                .requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.GET, "/api/patients")).permitAll()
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
                .usernameParameter("email")
                .successHandler(customAuthenticationSuccessHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .sessionManagement(session -> session
                .sessionFixation().migrateSession()
                .invalidSessionUrl("/login?invalid-session=true")
                .maximumSessions(10)
                .expiredUrl("/login?session-expired=true")
            )
            .csrf(csrf -> csrf
                .ignoringRequestMatchers(
                    AntPathRequestMatcher.antMatcher("/setup/**"),
                    AntPathRequestMatcher.antMatcher("/setup")
                    // For APIs called by JavaScript, ensure CSRF is handled (e.g., by including the token in requests)
                    // or selectively disable CSRF for specific API POST/PUT/DELETE if they are protected by other means (e.g., JWTs).
                    // GET requests are generally not subject to CSRF protection by default.
                )
            );

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler customAuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            String redirectURL = "/";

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
            
            response.sendRedirect(request.getContextPath() + redirectURL);
        };
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}
