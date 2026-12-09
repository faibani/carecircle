package com.carecircle.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Medication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public String name;
    public String dose;
    public LocalDateTime takenTime;
}
