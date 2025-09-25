package com.quickbite.user;

import com.quickbite.user.dto.ChangePasswordRequest;
import com.quickbite.user.dto.UpdateUserProfileRequest;
import com.quickbite.user.dto.UserProfileDto;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserProfileService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new IllegalStateException("User not found"));
    }

    public UserProfileDto get() {
        User u = currentUser();
        return new UserProfileDto(u.getId(), u.getEmail(), u.getName(), u.getPhone());
    }

    public UserProfileDto update(UpdateUserProfileRequest req) {
        User u = currentUser();
        if (req.email() != null && !req.email().equalsIgnoreCase(u.getEmail())) {
            if (userRepository.existsByEmail(req.email())) {
                throw new IllegalArgumentException("Email already in use");
            }
            u.setEmail(req.email());
        }
        if (req.name() != null) u.setName(req.name());
        if (req.phone() != null) u.setPhone(req.phone());
        return new UserProfileDto(u.getId(), u.getEmail(), u.getName(), u.getPhone());
    }

    public void changePassword(ChangePasswordRequest req) {
        User u = currentUser();
        if (!passwordEncoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw new IllegalArgumentException("Current password incorrect");
        }
        u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
    }
}