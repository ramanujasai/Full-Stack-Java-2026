package com.sample.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
        name = "progress",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_progress_enrollment_item", columnNames = {"enrollment_id", "path_item_id"})
        },
        indexes = {
                @Index(name = "idx_progress_learner_id", columnList = "learner_id"),
                @Index(name = "idx_progress_enrollment_id", columnList = "enrollment_id")
        }
)
public class Progress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "learner_id")
    private User learner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "path_item_id", nullable = false)
    private PathItem pathItem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ProgressStatus status = ProgressStatus.NOT_STARTED;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    @PreUpdate
    protected void syncLearner() {
        if (learner == null && enrollment != null) {
            learner = enrollment.getUser();
        }
    }
}
