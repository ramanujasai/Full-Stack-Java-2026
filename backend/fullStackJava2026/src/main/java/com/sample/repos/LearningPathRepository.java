package com.sample.repos;

import com.sample.entity.LearningPath;
import com.sample.entity.PathStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LearningPathRepository extends JpaRepository<LearningPath, Long>,
        JpaSpecificationExecutor<LearningPath> {
    Page<LearningPath> findByCreatorIdOrderByCreatedAtDesc(int creatorId, Pageable pageable);
    long countByStatus(PathStatus status);
}
