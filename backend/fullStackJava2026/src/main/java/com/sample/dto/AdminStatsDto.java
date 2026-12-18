package com.sample.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminStatsDto {
    private long totalUsers;
    private long activeUsers;
    private long learners;
    private long contributors;
    private long reviewers;
    private long admins;
    private long totalResources;
    private long approvedResources;
    private long pendingReviews;
    private long changesRequestedResources;
    private long publishedPaths;
    private long totalEnrollments;
}
