package com.quickbite.user.admin;

import java.time.Instant;
import java.util.Set;

public record AdminUserDto(Long id, String email, String name, String phone, Set<String> roles, boolean enabled, Instant createdAt) {}
