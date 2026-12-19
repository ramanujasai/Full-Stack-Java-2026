package com.sample.service;

import com.sample.dto.AuthResponse;
import com.sample.dto.ProfileUpdateRequest;
import com.sample.dto.RegisterRequest;
import com.sample.entity.Role;
import com.sample.entity.User;
import com.sample.exception.ApiException;
import com.sample.repos.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, passwordEncoder, jwtTokenProvider);
    }

    @Test
    void registerBlocksAdminSelfRegistration() {
        RegisterRequest req = new RegisterRequest("Mallory", "mallory@example.com", "Secret123", "ADMIN", "en");
        when(userRepository.existsByEmail("mallory@example.com")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> authService.register(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerBlocksReviewerSelfRegistration() {
        RegisterRequest req = new RegisterRequest("Mallory", "mallory@example.com", "Secret123", "REVIEWER", "en");
        when(userRepository.existsByEmail("mallory@example.com")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> authService.register(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerAllowsLearnerAndReturnsProfileFields() {
        RegisterRequest req = new RegisterRequest("Priya", "Priya@Example.com", "Secret123", "LEARNER", "te");
        when(userRepository.existsByEmail("priya@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(7);
            return u;
        });
        when(jwtTokenProvider.generateToken(any(User.class))).thenReturn("jwt-token");

        AuthResponse res = authService.register(req);

        assertEquals("jwt-token", res.getToken());
        assertEquals("Priya", res.getName());
        assertEquals("priya@example.com", res.getEmail());
        assertEquals("LEARNER", res.getRole());
        assertEquals(java.util.List.of("LEARNER"), res.getRoles());
        assertEquals("te", res.getPreferredLanguage());
    }

    @Test
    void registerSupportsMultipleSelfServiceRoles() {
        RegisterRequest req = new RegisterRequest("Asha", "asha@example.com", "Secret123", null, java.util.List.of("LEARNER", "CONTRIBUTOR"), "hi");
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(8);
            return u;
        });
        when(jwtTokenProvider.generateToken(any(User.class))).thenReturn("jwt-multi");

        AuthResponse res = authService.register(req);

        assertEquals("jwt-multi", res.getToken());
        assertEquals("LEARNER,CONTRIBUTOR", res.getRole());
        assertEquals(java.util.List.of("LEARNER", "CONTRIBUTOR"), res.getRoles());
    }

    @Test
    void loginRejectsDeactivatedUser() {
        User disabled = User.builder()
                .id(3)
                .name("Disabled User")
                .email("disabled@example.com")
                .password(passwordEncoder.encode("Secret123"))
                .role(Role.LEARNER)
                .active(false)
                .build();
        when(userRepository.findByEmail("disabled@example.com")).thenReturn(Optional.of(disabled));

        ApiException ex = assertThrows(ApiException.class, () -> authService.login("disabled@example.com", "Secret123"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void updateProfileUpdatesNameAndPreferredLanguage() {
        User existing = User.builder()
                .id(12)
                .name("Priya")
                .email("priya@openpath.edu")
                .password("encoded")
                .role("LEARNER")
                .preferredLanguage("en")
                .active(true)
                .build();
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse updated = authService.updateProfile(existing, new ProfileUpdateRequest("Priya Sharma", "TE"));

        assertEquals("Priya Sharma", updated.getName());
        assertEquals("te", updated.getPreferredLanguage());
        assertEquals("LEARNER", updated.getRole());
    }
}
