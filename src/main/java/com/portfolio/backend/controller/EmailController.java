package com.portfolio.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.mail.*;
import jakarta.mail.internet.*;

import java.util.Map;
import java.util.Properties;

@RestController
@CrossOrigin(origins = "*")  // Equivalent to Flask-CORS
public class EmailController {

    // ─── Home Route ────────────────────────────────────────────────────────────
    @GetMapping("/")
    public String home() {
        // Serve your index.html via Spring Boot's static resources
        // Place index.html in: src/main/resources/static/index.html
        return "redirect:/index.html";
    }

    // ─── Send Email Route ───────────────────────────────────────────────────────
    @PostMapping("/send-email")
    public ResponseEntity<Map<String, String>> sendEmail(@RequestBody Map<String, String> data) {

        // 1. Get data from request body (equivalent to request.json in Flask)
        String name    = data.getOrDefault("user_name",  "");
        String email   = data.getOrDefault("user_email", "");
        String phone   = data.getOrDefault("user_phone", "N/A");
        String message = data.getOrDefault("message",    "");

        // 2. Securely get credentials from environment variables
        //    Set these on Render: EMAIL_USER and EMAIL_PASS
        String senderEmail  = System.getenv("EMAIL_USER");
        String appPassword  = System.getenv("EMAIL_PASS");

        // Safety check
        if (senderEmail == null || appPassword == null ||
            senderEmail.isEmpty() || appPassword.isEmpty()) {
            System.err.println("Error: Missing email credentials in environment variables.");
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("status", "error", "message", "Server configuration error."));
        }

        // 3. Configure Gmail SMTP (SSL on port 465)
        Properties props = new Properties();
        props.put("mail.smtp.host",               "smtp.gmail.com");
        props.put("mail.smtp.port",               "465");
        props.put("mail.smtp.auth",               "true");
        props.put("mail.smtp.socketFactory.port", "465");
        props.put("mail.smtp.socketFactory.class","javax.net.ssl.SSLSocketFactory");

        final String finalSenderEmail = senderEmail;
        final String finalAppPassword = appPassword;

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(finalSenderEmail, finalAppPassword);
            }
        });

        // 4. Format and send the email
        try {
            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(senderEmail));
            msg.addRecipient(Message.RecipientType.TO, new InternetAddress(senderEmail));
            msg.setSubject("New Portfolio Message from " + name);
            msg.setText(
                "Name: "    + name    + "\n" +
                "Email: "   + email   + "\n" +
                "Phone: "   + phone   + "\n\n" +
                "Message:\n" + message
            );

            Transport.send(msg);

            return ResponseEntity
                .ok(Map.of("status", "success", "message", "Email sent!"));

        } catch (MessagingException e) {
            System.err.println("SMTP Error: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("status", "error", "message", "Failed to send email."));
        }
    }
}
