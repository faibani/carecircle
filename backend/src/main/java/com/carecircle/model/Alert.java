package com.carecircle.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Saved when a reading is outside the target range and a caregiver is linked
@Entity
public class Alert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public String patientName;
    public Long caregiverId;
    @Column(length = 500)
    public String message;
    public double glucose;
    public boolean emailSent;
    public LocalDateTime createdAt = LocalDateTime.now();
}
