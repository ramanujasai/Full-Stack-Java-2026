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
        name = "resource_language_variants",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_variant_resource_lang", columnNames = {"resource_id", "language_code"})
        },
        indexes = {
                @Index(name = "idx_variants_language_code", columnList = "language_code"),
                @Index(name = "idx_variants_format", columnList = "format"),
                @Index(name = "idx_variants_resource_id", columnList = "resource_id"),
                @Index(name = "idx_variants_lang_lb", columnList = "language_code, low_bandwidth"),
                @Index(name = "idx_variants_lang_size", columnList = "language_code, file_size_mb")
        }
)
public class ResourceLanguageVariant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resource_id", nullable = false)
    private LearningResource resource;

    @Column(name = "language_code", nullable = false, length = 16)
    private String languageCode;

    @Column(nullable = false, length = 1000)
    private String url;

    @Column(name = "file_size_mb", nullable = false)
    @Builder.Default
    private Double fileSizeMb = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceFormat format;

    @Column(name = "low_bandwidth", nullable = false)
    @Builder.Default
    private boolean lowBandwidth = false;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
    private LocalDateTime updatedAt;

    @Transient
    public boolean isLowBandwidth(double maxMb) {
        return fileSizeMb != null && fileSizeMb <= maxMb;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (fileSizeMb == null) fileSizeMb = 0.0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        if (fileSizeMb == null) fileSizeMb = 0.0;
    }
}
