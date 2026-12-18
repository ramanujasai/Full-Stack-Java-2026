package com.sample.service;

import com.sample.dto.AdminUserDto;
import com.sample.dto.RoleUpdateRequest;
import com.sample.entity.Role;
import com.sample.entity.User;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningPathRepository;
import com.sample.repos.LearningResourceRepository;
import com.sample.repos.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private LearningResourceRepository resourceRepository;
    @Mock
    private LearningPathRepository pathRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private ResourceService resourceService;

    private AdminService adminService;
    private User admin;

    @BeforeEach
    void setUp() {
        adminService = new AdminService(
                userRepository, resourceRepository, pathRepository, enrollmentRepository, resourceService);
        admin = User.builder().id(1).name("Admin").email("admin@openpath.edu").role("ADMIN").build();
    }

    @Test
    void updateUserRolesAssignsMultipleCommaSeparatedRoles() {
        User target = User.builder().id(5).name("Arjun").email("arjun@openpath.edu").role("LEARNER,CONTRIBUTOR").build();
        when(userRepository.findById(5)).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminUserDto dto = adminService.updateUserRoles(
                admin, 5, new RoleUpdateRequest(null, List.of("LEARNER", "CONTRIBUTOR", "REVIEWER")));

        assertEquals("LEARNER,CONTRIBUTOR,REVIEWER", target.getRole());
        assertEquals("LEARNER,CONTRIBUTOR,REVIEWER", dto.getRole());
        assertEquals(List.of("LEARNER", "CONTRIBUTOR", "REVIEWER"), dto.getRoles());
    }
}
