package com.sample.repos;

import com.sample.entity.LearningResource;
import com.sample.entity.ResourceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long>,
        JpaSpecificationExecutor<LearningResource> {

    Page<LearningResource> findByCreatedByIdOrderByUpdatedAtDesc(int userId, Pageable pageable);

    Page<LearningResource> findByStatusOrderByCreatedAtAsc(ResourceStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"variants", "createdBy"})
    Optional<LearningResource> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"variants", "createdBy"})
    List<LearningResource> findWithVariantsByIdIn(List<Long> ids);

    @EntityGraph(attributePaths = {"variants", "createdBy"})
    List<LearningResource> findWithVariantsByStatus(ResourceStatus status);

    List<LearningResource> findByStatus(ResourceStatus status);

    long countByStatus(ResourceStatus status);

    long countByStatusAndAccessibilityVerifiedTrue(ResourceStatus status);

    @Query("SELECT r.level, COUNT(r) FROM LearningResource r WHERE r.status = :status GROUP BY r.level")
    List<Object[]> countByLevelForStatus(@Param("status") ResourceStatus status);
}
