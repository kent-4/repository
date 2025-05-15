package com.clinic.appointment_system.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import com.clinic.appointment_system.service.UserService;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    
    // Use constructor injection with the password encoder from separate config
    public SecurityConfig(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }
    
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider auth = new DaoAuthenticationProvider();
        auth.setUserDetailsService(userService);
        auth.setPasswordEncoder(passwordEncoder);
        return auth;
    }
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                		"/request-transaction-report",
                		"/send-transaction-report",
                        "/favicon.ico",
                        "/booking-confirmation",
                        "/api/services/**",
                    "/book-appointment", 
                    "/book-service",
                    "/", 
                    "/css/**", 
                    "/js/**", 
                    "/images/**",
                    "/api/doctors/**", 
                    "/signup/**",  
                    "/verify-admin",
                    "/verify-doctor",
                    "/setup/**",
                    "/setup",
                    "/login",
                    "/api/patients",
                    "/error"
                ).permitAll()
                .requestMatchers("/admin/dashboard").hasAuthority("ROLE_ADMIN")
                .requestMatchers("/doctor/**").hasAuthority("ROLE_DOCTOR")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .successHandler(customAuthenticationSuccessHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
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
            		// CSRF is disabled for setup endpoints to allow initial system configuration
            	    // through programmatic API calls without CSRF tokens
                .ignoringRequestMatchers("/setup/**", "/setup")
            );
            
        http.authenticationProvider(authenticationProvider());
        return http.build();
    }
    
    @Bean
    public AuthenticationSuccessHandler customAuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            String redirectURL = "/";
            
            if (authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
                redirectURL = "/admin/dashboard";
            } else if (authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_DOCTOR"))) {
                redirectURL = "/doctor/dashboard";
            }
            
            response.sendRedirect(redirectURL);
        };
    }
    
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}