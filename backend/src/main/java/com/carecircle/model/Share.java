package com.carecircle.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// An invite from a patient to a doctor, nurse or caregiver.
// status is: PENDING, ACCEPTED, DECLINED or REVOKED
@Entity
public class Share {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public String patientName;
    public String inviteeEmail;
    public Long inviteeId;          // filled in when we know the account
    public String inviteeName;
    public String inviteeRole;
    public String status;
    public boolean canSeeReadings;
    public boolean canSeeMeals;
    public boolean canSeeMedication;
    public LocalDateTime createdAt = LocalDateTime.now();
}
