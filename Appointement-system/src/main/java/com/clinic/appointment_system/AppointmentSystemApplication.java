package com.clinic.appointment_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder; // Import this
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer; // Import this
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AppointmentSystemApplication extends SpringBootServletInitializer { // Extend SpringBootServletInitializer

	public static void main(String[] args) {
		SpringApplication.run(AppointmentSystemApplication.class, args);
	}

	/**
	 * Configure the application when it's deployed as a WAR file to an external servlet container.
	 * This method is called by the servlet container to initialize the Spring application context.
	 *
	 * @param application The SpringApplicationBuilder instance.
	 * @return The configured SpringApplicationBuilder.
	 */
	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
		// Point the builder to the main application class
		return application.sources(AppointmentSystemApplication.class);
	}
}
