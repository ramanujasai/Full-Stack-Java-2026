package com.sample.service;

import com.sample.dto.AuthResponse;
import com.sample.dto.RegisterRequest;
import com.sample.entity.Role;
import com.sample.entity.User;
import com.sample.repos.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }
        
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.valueOf(request.getRole().toUpperCase()))
                .preferredLanguage(request.getPreferredLanguage() != null ? 
                        request.getPreferredLanguage() : "en")
                .build();
        
        userRepository.save(user);
        String token = jwtTokenProvider.generateToken(user.getEmail());
        
        return new AuthResponse(token, user.getId(), user.getEmail(), 
                user.getRole().toString(), "User registered successfully");
    }
    
    public AuthResponse login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid password");
        }
        
        String token = jwtTokenProvider.generateToken(user.getEmail());
        return new AuthResponse(token, user.getId(), user.getEmail(), 
                user.getRole().toString(), "Login successful");
    }
}