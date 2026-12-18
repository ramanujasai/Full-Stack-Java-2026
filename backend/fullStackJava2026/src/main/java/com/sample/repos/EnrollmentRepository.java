package com.sample.repos;

import com.sample.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByUserIdOrderByEnrolledAtDesc(int userId);
    Optional<Enrollment> findByUserIdAndLearningPathId(int userId, Long learningPathId);
    boolean existsByUserIdAndLearningPathId(int userId, Long learningPathId);
}
