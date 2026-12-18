package com.sample.repos;

import com.sample.entity.Progress;
import com.sample.entity.ProgressStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressRepository extends JpaRepository<Progress, Long> {
    List<Progress> findByEnrollmentIdOrderByPathItemSequenceNoAsc(Long enrollmentId);
    Optional<Progress> findByEnrollmentIdAndPathItemId(Long enrollmentId, Long pathItemId);
    long countByEnrollmentIdAndStatus(Long enrollmentId, ProgressStatus status);
}
