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
        name = "accessibility_reviews",
        indexes = {
                @Index(name = "idx_reviews_resource_id", columnList = "resource_id"),
                @Index(name = "idx_reviews_reviewer_id", columnList = "reviewer_id")
        }
)
public class AccessibilityReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resource_id", nullable = false)
    private LearningResource resource;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id", nullable = false)
    private User reviewer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReviewDecision decision;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "captionsOrTranscript", column = @Column(name = "vr_captions_or_transcript")),
            @AttributeOverride(name = "keyboardNavigation", column = @Column(name = "vr_keyboard_navigation")),
            @AttributeOverride(name = "altText", column = @Column(name = "vr_alt_text")),
            @AttributeOverride(name = "readableContrast", column = @Column(name = "vr_readable_contrast")),
            @AttributeOverride(name = "accessibleFormat", column = @Column(name = "vr_accessible_format"))
    })
    @Builder.Default
    private AccessibilityChecklist verifiedChecklist = new AccessibilityChecklist();

    @Column(columnDefinition = "TEXT")
    private String comments;

    @Column(name = "reviewed_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime reviewedAt;

    @PrePersist
    protected void onCreate() {
        if (reviewedAt == null) reviewedAt = LocalDateTime.now();
        if (verifiedChecklist == null) verifiedChecklist = new AccessibilityChecklist();
    }
}
