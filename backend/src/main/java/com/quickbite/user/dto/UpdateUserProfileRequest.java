package com.quickbite.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserProfileRequest(@NotBlank @Size(max=80) String name,
                                       @Email String email,
                                       @Size(max=20) String phone) {}