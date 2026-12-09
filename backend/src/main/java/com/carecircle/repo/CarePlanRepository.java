package com.carecircle.repo;

import com.carecircle.model.CarePlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CarePlanRepository extends JpaRepository<CarePlan, Long> {
    List<CarePlan> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}
