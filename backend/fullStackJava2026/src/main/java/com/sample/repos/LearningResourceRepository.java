package com.sample.repos;

import com.sample.entity.LearningResource;
import com.sample.entity.ResourceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long>,
        JpaSpecificationExecutor<LearningResource> {
    Page<LearningResource> findByCreatedByIdOrderByUpdatedAtDesc(int userId, Pageable pageable);
    Page<LearningResource> findByStatusOrderByCreatedAtAsc(ResourceStatus status, Pageable pageable);
    List<LearningResource> findByStatus(ResourceStatus status);
    long countByStatus(ResourceStatus status);
}
