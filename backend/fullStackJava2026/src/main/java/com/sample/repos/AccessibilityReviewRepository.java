package com.sample.repos;

import com.sample.entity.AccessibilityReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccessibilityReviewRepository extends JpaRepository<AccessibilityReview, Long> {
    Optional<AccessibilityReview> findTopByResourceIdOrderByReviewedAtDesc(Long resourceId);
    List<AccessibilityReview> findByResourceIdInOrderByReviewedAtDesc(List<Long> resourceIds);
    Page<AccessibilityReview> findByReviewerIdOrderByReviewedAtDesc(int reviewerId, Pageable pageable);
}
