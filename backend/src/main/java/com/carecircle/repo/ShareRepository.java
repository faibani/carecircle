package com.carecircle.repo;

import com.carecircle.model.Share;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ShareRepository extends JpaRepository<Share, Long> {
    List<Share> findByPatientIdOrderByIdDesc(Long patientId);
    List<Share> findByPatientIdAndStatus(Long patientId, String status);
    List<Share> findByInviteeEmailIgnoreCaseAndStatus(String email, String status);
    List<Share> findByInviteeIdAndStatus(Long inviteeId, String status);
    Optional<Share> findByPatientIdAndInviteeEmailIgnoreCase(Long patientId, String email);
    Optional<Share> findByPatientIdAndInviteeIdAndStatus(Long patientId, Long inviteeId, String status);
}
