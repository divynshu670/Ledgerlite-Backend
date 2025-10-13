//service/UserService
package com.ledgerlite.auth.service;

import com.ledgerlite.auth.dto.LoginRequest;
import com.ledgerlite.auth.dto.SignupRequest;
import com.ledgerlite.auth.entity.UserEntity;
import com.ledgerlite.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.time.Instant;
import java.util.Optional;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    public UserEntity signup(SignupRequest request) {
        Optional<UserEntity> exists = userRepository.findByEmail(request.getEmail());
        if (exists.isPresent()) {
            throw new IllegalArgumentException("Email already exists");
        }
        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .roles("ROLE_USER")
                .createdAt(Instant.now())
                .build();
        return userRepository.save(user);
    }


    public UserEntity authenticate(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return user;
    }
}