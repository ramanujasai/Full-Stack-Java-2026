package com.sample.repos;

import com.sample.entity.Enrollment;
import com.sample.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    @EntityGraph(attributePaths = {"learningPath", "learningPath.items", "learningPath.items.resource"})
    List<Enrollment> findByUserIdOrderByEnrolledAtDesc(int userId);

    Optional<Enrollment> findByUserIdAndLearningPathId(int userId, Long learningPathId);

    boolean existsByUserIdAndLearningPathId(int userId, Long learningPathId);

    long countByStatus(EnrollmentStatus status);
}
