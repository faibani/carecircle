package com.carecircle.repo;

import com.carecircle.model.Medication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicationRepository extends JpaRepository<Medication, Long> {
    List<Medication> findByPatientIdOrderByTakenTimeDesc(Long patientId);
}
