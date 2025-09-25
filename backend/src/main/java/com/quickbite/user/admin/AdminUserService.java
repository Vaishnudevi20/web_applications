package com.quickbite.user.admin;

import com.quickbite.user.User;
import com.quickbite.user.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@Transactional
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) { this.userRepository = userRepository; }

    public Page<AdminUserDto> list(int page, int size, String sort, String dir, String q) {
        Sort s;
        if (dir == null || dir.equalsIgnoreCase("desc")) s = Sort.by(sort == null ? "createdAt" : sort).descending();
        else s = Sort.by(sort).ascending();
        Pageable pageable = PageRequest.of(page, Math.min(Math.max(size,1), 100), s);
        Page<User> users = userRepository.findAll(pageable);
        return users.map(u -> new AdminUserDto(u.getId(), u.getEmail(), u.getName(), u.getPhone(), u.getRoles(), u.isEnabled(), u.getCreatedAt()));
    }

    public AdminUserDto setEnabled(Long id, boolean enabled) {
        User u = userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found"));
        u.setEnabled(enabled);
        return new AdminUserDto(u.getId(), u.getEmail(), u.getName(), u.getPhone(), u.getRoles(), u.isEnabled(), u.getCreatedAt());
    }
}
