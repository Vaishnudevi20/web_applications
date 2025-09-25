package com.quickbite.user;

import com.quickbite.user.dto.ChangePasswordRequest;
import com.quickbite.user.dto.UpdateUserProfileRequest;
import com.quickbite.user.dto.UserProfileDto;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/me")
@PreAuthorize("hasRole('USER')")
public class UserProfileController {

    private final UserProfileService service;

    public UserProfileController(UserProfileService service) { this.service = service; }

    @GetMapping
    public UserProfileDto me() { return service.get(); }

    @PutMapping
    public UserProfileDto update(@RequestBody @Valid UpdateUserProfileRequest req) { return service.update(req); }

    @PostMapping("/password")
    public void changePassword(@RequestBody @Valid ChangePasswordRequest req) { service.changePassword(req); }
}