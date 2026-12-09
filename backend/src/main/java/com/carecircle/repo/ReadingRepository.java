package com.carecircle.repo;

import com.carecircle.model.Reading;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadingRepository extends JpaRepository<Reading, Long> {
    List<Reading> findByPatientIdOrderByReadingTimeDesc(Long patientId);
    List<Reading> findByPatientIdAndReadingTimeAfterOrderByReadingTimeDesc(Long patientId, LocalDateTime after);
    Optional<Reading> findFirstByPatientIdOrderByReadingTimeDesc(Long patientId);
}
