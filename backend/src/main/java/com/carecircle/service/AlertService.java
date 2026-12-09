package com.carecircle.service;

import com.carecircle.model.Alert;
import com.carecircle.model.CarePlan;
import com.carecircle.model.Reading;
import com.carecircle.model.Share;
import com.carecircle.model.User;
import com.carecircle.repo.AlertRepository;
import com.carecircle.repo.ShareRepository;
import com.carecircle.repo.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

// When a reading is outside the range, every linked caregiver gets an alert (saved + email)
@Service
public class AlertService {

    @Autowired
    private ShareRepository shares;
    @Autowired
    private UserRepository users;
    @Autowired
    private AlertRepository alerts;
    @Autowired
    private ReportService reports;

    // This is only there when spring.mail.host is set, so it can be null
    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;
    @Value("${app.mail.from:carecircle@localhost}")
    private String mailFrom;

    public void checkReading(User patient, Reading reading) {
        CarePlan plan = reports.currentPlan(patient.id);
        String status = reports.statusOf(reading.glucose, plan);
        if (status.equals("IN_RANGE")) return;   // nothing is sent for readings inside the range

        String word = status.equals("HIGH") ? "above" : "below";
        String message = patient.fullName + " logged " + reading.glucose + " mmol/L at "
                + reading.readingTime.toString().replace("T", " ")
                + ". This is " + word + " the target range ("
                + reports.low(plan) + " - " + reports.high(plan) + ").";

        for (Share share : shares.findByPatientIdAndStatus(patient.id, "ACCEPTED")) {
            if (!share.canSeeReadings || share.inviteeId == null) continue;
            User caregiver = users.findById(share.inviteeId).orElse(null);
            if (caregiver == null || !"CAREGIVER".equals(caregiver.role)) continue;

            Alert alert = new Alert();
            alert.patientId = patient.id;
            alert.patientName = patient.fullName;
            alert.caregiverId = caregiver.id;
            alert.glucose = reading.glucose;
            alert.message = message;
            alert.emailSent = sendEmail(caregiver.email, message);
            alerts.save(alert);
        }
    }

    private boolean sendEmail(String to, String message) {
        System.out.println("[CareCircle ALERT EMAIL] to " + to + ": " + message);
        if (!mailEnabled || mailSender == null) return false;
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(mailFrom);
            mail.setTo(to);
            mail.setSubject("CareCircle alert: reading outside range");
            mail.setText(message);
            mailSender.send(mail);
            return true;
        } catch (Exception e) {
            System.out.println("Could not send email: " + e.getMessage());
            return false;
        }
    }
}
