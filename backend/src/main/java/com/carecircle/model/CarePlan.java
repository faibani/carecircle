package com.carecircle.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// A health/diet plan written by a doctor. Every edit is a NEW row, so old versions stay as history.
@Entity
public class CarePlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public Long doctorId;
    public String doctorName;
    public double targetLow;        // mmol/L
    public double targetHigh;       // mmol/L
    public double dailyCarbLimit;   // grams
    @Column(length = 1000)
    public String notes;
    public LocalDateTime createdAt = LocalDateTime.now();
}
