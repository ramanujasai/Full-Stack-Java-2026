package com.sample.service;

import com.sample.dto.AuthResponse;
import com.sample.dto.ProfileUpdateRequest;
import com.sample.dto.RegisterRequest;
import com.sample.entity.Role;
import com.sample.entity.User;
import com.sample.exception.ApiException;
import com.sample.repos.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        Set<Role> requestedRoles = resolveSelfRegistrationRoles(request);
        String language = (request.getPreferredLanguage() != null && !request.getPreferredLanguage().isBlank())
                ? request.getPreferredLanguage().trim().toLowerCase(Locale.ROOT)
                : "en";

        User user = User.builder()
                .name(request.getName().trim())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .preferredLanguage(language)
                .active(true)
                .build();
        user.setRoleSet(requestedRoles);

        userRepository.save(user);
        String token = jwtTokenProvider.generateToken(user);

        return toAuthResponse(user, token, "User registered successfully");
    }

    public AuthResponse login(String rawEmail, String password) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has been deactivated. Contact an administrator.");
        }

        String token = jwtTokenProvider.generateToken(user);
        return toAuthResponse(user, token, "Login successful");
    }

    public AuthResponse getCurrentUserProfile(User user) {
        return toAuthResponse(user, null, "Authenticated");
    }

    public AuthResponse updateProfile(User user, ProfileUpdateRequest request) {
        user.setName(request.getName().trim());
        if (request.getPreferredLanguage() != null && !request.getPreferredLanguage().isBlank()) {
            user.setPreferredLanguage(request.getPreferredLanguage().trim().toLowerCase(Locale.ROOT));
        }
        User saved = userRepository.save(user);
        return toAuthResponse(saved, null, "Profile updated successfully");
    }

    private AuthResponse toAuthResponse(User user, String token, String message) {
        List<String> roleNames = user.getRoleSet().stream().map(Enum::name).toList();
        String commaRoles = String.join(",", roleNames);
        return AuthResponse.builder()
                .token(token)
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(commaRoles)
                .roles(roleNames)
                .preferredLanguage(user.getPreferredLanguage())
                .message(message)
                .build();
    }

    private Set<Role> resolveSelfRegistrationRoles(RegisterRequest request) {
        List<String> rawList = new ArrayList<>();
        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            rawList.addAll(request.getRoles());
        } else if (request.getRole() != null && !request.getRole().isBlank()) {
            for (String part : request.getRole().split(",")) {
                if (!part.isBlank()) {
                    rawList.add(part);
                }
            }
        }

        Set<Role> resolved = EnumSet.of(Role.LEARNER);
        for (String rawRole : rawList) {
            if (rawRole == null || rawRole.isBlank()) continue;
            Role parsed;
            try {
                parsed = Role.valueOf(rawRole.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported role: " + rawRole);
            }
            if (parsed != Role.LEARNER && parsed != Role.CONTRIBUTOR) {
                throw new ApiException(HttpStatus.FORBIDDEN,
                        "Self-registration is restricted to LEARNER and CONTRIBUTOR accounts.");
            }
            resolved.add(parsed);
        }
        return resolved;
    }
}
