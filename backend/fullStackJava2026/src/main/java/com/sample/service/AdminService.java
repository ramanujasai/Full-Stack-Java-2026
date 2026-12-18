package com.sample.service;

import com.sample.dto.AdminStatsDto;
import com.sample.dto.AdminUserDto;
import com.sample.dto.ResourceDto;
import com.sample.dto.RoleUpdateRequest;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningPathRepository;
import com.sample.repos.LearningResourceRepository;
import com.sample.repos.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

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
                .filter(u -> finalRole == null || u.hasRole(finalRole))
                .filter(u -> query.isEmpty()
                        || u.getName().toLowerCase(Locale.ROOT).contains(query)
                        || u.getEmail().toLowerCase(Locale.ROOT).contains(query))
                .map(this::toUserDto)
                .toList();
    }

    @Transactional
    public AdminUserDto updateUserRole(User admin, int targetUserId, String rawRole) {
        RoleUpdateRequest request = new RoleUpdateRequest();
        request.setRole(rawRole);
        return updateUserRoles(admin, targetUserId, request);
    }

    @Transactional
    public AdminUserDto updateUserRoles(User admin, int targetUserId, RoleUpdateRequest request) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));

        if (request != null && request.getRoles() != null && request.getRoles().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Roles array cannot be empty.");
        }

        List<String> rawRoles = new ArrayList<>();
        if (request != null && request.getRoles() != null) {
            rawRoles.addAll(request.getRoles());
        } else if (request != null && request.getRole() != null && !request.getRole().isBlank()) {
            for (String part : request.getRole().split(",")) {
                if (!part.isBlank()) {
                    rawRoles.add(part);
                }
            }
        }

        if (rawRoles.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one role is required.");
        }

        Set<Role> nextRoles = new LinkedHashSet<>();
        for (String rawRole : rawRoles) {
            try {
                nextRoles.add(Role.valueOf(rawRole.trim().toUpperCase(Locale.ROOT)));
            } catch (Exception ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role: " + rawRole);
            }
        }

        if (target.getId() == admin.getId() && !nextRoles.contains(Role.ADMIN)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot remove your own ADMIN role.");
        }

        target.setRoleSet(nextRoles);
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
                .learners(userRepository.countByAnyRoleName(Role.LEARNER.name()))
                .contributors(userRepository.countByAnyRoleName(Role.CONTRIBUTOR.name()))
                .reviewers(userRepository.countByAnyRoleName(Role.REVIEWER.name()))
                .admins(userRepository.countByAnyRoleName(Role.ADMIN.name()))
                .totalResources(resourceRepository.count())
                .approvedResources(resourceRepository.countByStatus(ResourceStatus.APPROVED))
                .pendingReviews(resourceRepository.countByStatus(ResourceStatus.PENDING_REVIEW))
                .changesRequestedResources(resourceRepository.countByStatus(ResourceStatus.REJECTED))
                .publishedPaths(pathRepository.countByStatus(PathStatus.PUBLISHED))
                .totalEnrollments(enrollmentRepository.count())
                .build();
    }

    @Transactional(readOnly = true)
    public Page<ResourceDto> getAllResources(int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<LearningResource> pageRes = resourceRepository.findAll(pageable);
        if (pageRes.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }
        List<Long> ids = pageRes.getContent().stream().map(LearningResource::getId).toList();
        Map<Long, LearningResource> hydratedById = resourceRepository.findWithVariantsByIdIn(ids).stream()
                .collect(Collectors.toMap(LearningResource::getId, Function.identity()));
        List<ResourceDto> dtos = ids.stream()
                .map(hydratedById::get)
                .filter(Objects::nonNull)
                .map(r -> resourceService.toDto(r, Collections.emptySet(), null))
                .toList();
        return new PageImpl<>(dtos, pageable, pageRes.getTotalElements());
    }

    @Transactional
    public ResourceDto updateResourceStatus(Long resourceId, String rawStatus) {
        LearningResource resource = resourceRepository.findDetailedById(resourceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource not found."));
        ResourceStatus nextStatus = resourceService.parseStatus(rawStatus);
        if (nextStatus == ResourceStatus.APPROVED) {
            resourceService.validateCompletenessForPublication(resource);
            resource.setAccessibilityVerified(true);
        } else {
            resource.setAccessibilityVerified(false);
        }
        resource.setStatus(nextStatus);
        return resourceService.toDto(resourceRepository.save(resource), Collections.emptySet(), null);
    }

    private AdminUserDto toUserDto(User user) {
        List<String> roleNames = user.getRoleSet().stream().map(Enum::name).toList();
        return AdminUserDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(String.join(",", roleNames))
                .roles(roleNames)
                .preferredLanguage(user.getPreferredLanguage())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
