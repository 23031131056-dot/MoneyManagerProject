
package com.NirajCS.MoneyManager.services;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailService {
    
    private String fromEmail = "nirajyadav9136@gmail.com";

    private final JavaMailSender mailSender;

    public boolean sendEmail(String toEmail, String subject, String body) {
       try {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
        System.out.println("Email sent successfully to: " + toEmail);
        return true;
        
       } catch (Exception e) {
        System.err.println("Failed to send email: " + e.getMessage());
        e.printStackTrace();
        // Don't throw exception - return false instead to allow signup to complete
        return false;
       }
    } 
}
