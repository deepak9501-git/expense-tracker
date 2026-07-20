package com.expensetracker.controller;

import com.expensetracker.dto.PasswordChangeRequest;
import com.expensetracker.dto.ProfileUpdateRequest;
import com.expensetracker.dto.UserResponse;
import com.expensetracker.security.SecurityUtils;
import com.expensetracker.service.ProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public UserResponse getProfile() {
        return profileService.getProfile(SecurityUtils.currentUserId());
    }

    @PutMapping
    public UserResponse updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return profileService.updateProfile(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        profileService.changePassword(SecurityUtils.currentUserId(), request);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }
}
