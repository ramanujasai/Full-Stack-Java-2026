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
@Table(name = "learning_resources")
public class LearningResource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 120)
    private String topic;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 16)
    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceLevel level;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceFormat format;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false, length = 1000)
    private String url;

    @Column(name = "file_size_mb")
    @Builder.Default
    private Double fileSizeMb = 0.0;

    @Column(name = "low_bandwidth", nullable = false)
    @Builder.Default
    private boolean lowBandwidth = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ResourceStatus status = ResourceStatus.SUBMITTED;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (selfReportedChecklist == null) selfReportedChecklist = new AccessibilityChecklist();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
