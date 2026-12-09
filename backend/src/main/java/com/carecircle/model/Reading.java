package com.carecircle.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// A blood sugar reading in mmol/L
@Entity
public class Reading {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public double glucose;
    public LocalDateTime readingTime;
    @Column(length = 500)
    public String note;

    @Transient
    public String status;   // IN_RANGE, HIGH or LOW (not saved, filled in before sending)
}
