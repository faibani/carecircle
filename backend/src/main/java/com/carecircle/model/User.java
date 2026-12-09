package com.carecircle.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

// One row per account. role is: PATIENT, DOCTOR, NURSE, CAREGIVER or ADMIN
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String fullName;
    @Column(unique = true)
    public String email;
    @JsonIgnore
    public String passwordHash;
    public String role;
    public String licenseNumber;          // only for doctors and nurses
    public boolean verified;              // doctors and nurses must be verified by an admin
    public boolean active = true;
    public LocalDateTime createdAt = LocalDateTime.now();
}
