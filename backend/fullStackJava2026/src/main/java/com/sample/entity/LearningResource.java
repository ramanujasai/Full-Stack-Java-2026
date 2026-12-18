package com.sample.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
        name = "learning_resources",
        indexes = {
                @Index(name = "idx_resources_level", columnList = "level"),
                @Index(name = "idx_resources_topic", columnList = "topic"),
                @Index(name = "idx_resources_status", columnList = "status"),
                @Index(name = "idx_resources_contributor_id", columnList = "contributor_id"),
                @Index(name = "idx_resources_status_level", columnList = "status, level")
        }
)
public class LearningResource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contributor_id", nullable = false)
    private User createdBy;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 120)
    private String topic;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceLevel level;

    @Column(name = "duration_minutes", nullable = false)
    @Builder.Default
    private Integer durationMinutes = 15;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ResourceStatus status = ResourceStatus.PENDING_REVIEW;

    @Column(name = "accessibility_verified", nullable = false)
    @Builder.Default
    private boolean accessibilityVerified = false;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "captionsOrTranscript", column = @Column(name = "sr_captions_or_transcript")),
            @AttributeOverride(name = "keyboardNavigation", column = @Column(name = "sr_keyboard_navigation")),
            @AttributeOverride(name = "altText", column = @Column(name = "sr_alt_text")),
            @AttributeOverride(name = "readableContrast", column = @Column(name = "sr_readable_contrast")),
            @AttributeOverride(name = "accessibleFormat", column = @Column(name = "sr_accessible_format"))
    })
    @Builder.Default
    private AccessibilityChecklist selfReportedChecklist = new AccessibilityChecklist();

    @Column(name = "view_count", nullable = false)
    @Builder.Default
    private long viewCount = 0L;

    @OneToMany(mappedBy = "resource", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    @Builder.Default
    private List<ResourceLanguageVariant> variants = new ArrayList<>();

    @OneToMany(mappedBy = "resource", fetch = FetchType.LAZY)
    @Builder.Default
    private List<AccessibilityReview> reviews = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
    private LocalDateTime updatedAt;

    public void addVariant(ResourceLanguageVariant variant) {
        if (variants == null) {
            variants = new ArrayList<>();
        }
        variant.setResource(this);
        variants.add(variant);
    }

    @Transient
    public boolean isLowBandwidth(double maxMb) {
        if (variants == null || variants.isEmpty()) {
            return false;
        }
        return variants.stream().anyMatch(v -> v.isLowBandwidth(maxMb));
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (durationMinutes == null) durationMinutes = 15;
        if (selfReportedChecklist == null) selfReportedChecklist = new AccessibilityChecklist();
        if (variants == null) variants = new ArrayList<>();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
