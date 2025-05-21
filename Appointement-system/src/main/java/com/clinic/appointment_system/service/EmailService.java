package com.clinic.appointment_system.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage; // Keep for other parts of the app if they send plain text
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    // Existing method for plain text (can be kept or refactored if all emails become HTML)
    public void sendEmail(String to, String subject, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage(); // For plain text
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
        } catch (Exception e) { // Catch broader exception if mailSender.send can throw others
            System.err.println("Error sending plain text email: " + e.getMessage());
            throw new RuntimeException("Failed to send email", e);
        }
    }

    // New method for HTML emails
    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            // true = multipart message; true = HTML mail
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true); // Set to true to indicate HTML content
            mailSender.send(message);
        } catch (MessagingException e) {
            System.err.println("Error sending HTML email: " + e.getMessage());
            // Consider a more specific custom exception or logging strategy
            throw new RuntimeException("Failed to send HTML email", e);
        }
    }
}