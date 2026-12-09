package com.carecircle.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Meal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public String description;
    public double carbs;          // grams
    public LocalDateTime mealTime;
}
