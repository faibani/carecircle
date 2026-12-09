package com.carecircle.repo;

import com.carecircle.model.ViewLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ViewLogRepository extends JpaRepository<ViewLog, Long> {
    List<ViewLog> findByPatientIdOrderByViewedAtDesc(Long patientId);
    Optional<ViewLog> findFirstByPatientIdAndViewerIdOrderByViewedAtDesc(Long patientId, Long viewerId);
}
