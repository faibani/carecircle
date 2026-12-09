package com.carecircle.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Who looked at a patient's records and when
@Entity
public class ViewLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public Long viewerId;
    public String viewerName;
    public String viewerRole;
    public LocalDateTime viewedAt = LocalDateTime.now();
}
