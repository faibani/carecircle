package com.carecircle.repo;

import com.carecircle.model.Meal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface MealRepository extends JpaRepository<Meal, Long> {
    List<Meal> findByPatientIdOrderByMealTimeDesc(Long patientId);
    List<Meal> findByPatientIdAndMealTimeAfter(Long patientId, LocalDateTime after);
}
