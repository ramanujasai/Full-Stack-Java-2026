package com.sample.service;

import com.sample.dto.AdminStatsDto;
import com.sample.dto.AdminUserDto;
import com.sample.dto.ResourceDto;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningPathRepository;
import com.sample.repos.LearningResourceRepository;
import com.sample.repos.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final LearningResourceRepository resourceRepository;
    private final LearningPathRepository pathRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ResourceService resourceService;

    public AdminService(UserRepository userRepository,
                        LearningResourceRepository resourceRepository,
                        LearningPathRepository pathRepository,
                        EnrollmentRepository enrollmentRepository,
                        ResourceService resourceService) {
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.pathRepository = pathRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.resourceService = resourceService;
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> getUsers(String q, String roleFilter) {
        String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        Role parsedRole = null;
        if (roleFilter != null && !roleFilter.isBlank()) {
            try {
                parsedRole = Role.valueOf(roleFilter.trim().toUpperCase(Locale.ROOT));
            } catch (Exception ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role filter: " + roleFilter);
            }
        }
        Role finalRole = parsedRole;
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(u -> finalRole == null || u.getRole() == finalRole)
                .filter(u -> query.isEmpty()
                        || u.getName().toLowerCase(Locale.ROOT).contains(query)
                        || u.getEmail().toLowerCase(Locale.ROOT).contains(query))
                .map(this::toUserDto)
                .toList();
    }

    @Transactional
    public AdminUserDto updateUserRole(User admin, int targetUserId, String rawRole) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        Role newRole;
        try {
            newRole = Role.valueOf(rawRole.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role: " + rawRole);
        }
        if (target.getId() == admin.getId() && newRole != Role.ADMIN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot remove your own ADMIN role.");
        }
        target.setRole(newRole);
        return toUserDto(userRepository.save(target));
    }

    @Transactional
    public AdminUserDto updateUserStatus(User admin, int targetUserId, boolean active) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        if (target.getId() == admin.getId() && !active) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own admin account.");
        }
        target.setActive(active);
        return toUserDto(userRepository.save(target));
    }

    @Transactional(readOnly = true)
    public AdminStatsDto getStats() {
        return AdminStatsDto.builder()
                .totalUsers(userRepository.count())
                .activeUsers(userRepository.countByActiveTrue())
                .learners(userRepository.countByRole(Role.LEARNER))
                .contributors(userRepository.countByRole(Role.CONTRIBUTOR))
                .reviewers(userRepository.countByRole(Role.REVIEWER))
                .admins(userRepository.countByRole(Role.ADMIN))
                .totalResources(resourceRepository.count())
                .approvedResources(resourceRepository.countByStatus(ResourceStatus.APPROVED))
                .pendingReviews(resourceRepository.countByStatus(ResourceStatus.SUBMITTED))
                .changesRequestedResources(resourceRepository.countByStatus(ResourceStatus.CHANGES_REQUESTED))
                .publishedPaths(pathRepository.countByStatus(PathStatus.PUBLISHED))
                .totalEnrollments(enrollmentRepository.count())
                .build();
    }

    @Transactional(readOnly = true)
    public Page<ResourceDto> getAllResources(int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "updatedAt"));
        return resourceRepository.findAll(pageable)
                .map(r -> resourceService.toDto(r, Collections.emptySet(), null));
    }

    @Transactional
    public ResourceDto updateResourceStatus(Long resourceId, String rawStatus) {
        LearningResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource not found."));
        ResourceStatus nextStatus;
        try {
            nextStatus = ResourceStatus.valueOf(rawStatus.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid resource status: " + rawStatus);
        }
        resource.setStatus(nextStatus);
        if (nextStatus == ResourceStatus.APPROVED) {
            resource.setAccessibilityVerified(true);
        }
        return resourceService.toDto(resourceRepository.save(resource), Collections.emptySet(), null);
    }

    private AdminUserDto toUserDto(User user) {
        return AdminUserDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .preferredLanguage(user.getPreferredLanguage())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
