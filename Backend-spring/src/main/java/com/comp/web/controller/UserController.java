package com.comp.web.controller;

import com.comp.web.model.dto.request.ChangePasswordRequest;
import com.comp.web.model.dto.request.UpdateProfileRequest;
import com.comp.web.model.dto.response.MessageResponse;
import com.comp.web.model.dto.response.SingleResultDto;
import com.comp.web.model.dto.response.UserProfileResponse;
import com.comp.web.service.UserService;
import com.comp.web.service.impl.UserDetailsImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@Tag(name = "Users", description = "Your profile and other users' public profiles")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Your profile")
    public ResponseEntity<SingleResultDto<UserProfileResponse>> me(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(new SingleResultDto<>(userService.getMe(user.getId())));
    }

    @PutMapping("/me")
    @Operation(summary = "Update your profile", description = "Fields left out are unchanged; empty strings clear them")
    public ResponseEntity<SingleResultDto<UserProfileResponse>> updateMe(
            @AuthenticationPrincipal UserDetailsImpl user, @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(new SingleResultDto<>(userService.updateMe(user.getId(), request)));
    }

    @PutMapping("/me/password")
    @Operation(summary = "Change your password", description = "Signs you out everywhere")
    public ResponseEntity<MessageResponse> changePassword(
            @AuthenticationPrincipal UserDetailsImpl user, @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user.getId(), request);
        return ResponseEntity.ok(new MessageResponse("Password changed. Please sign in again."));
    }

    @GetMapping("/{username}")
    @Operation(summary = "A user's public profile")
    public ResponseEntity<SingleResultDto<UserProfileResponse>> profile(@PathVariable String username) {
        return ResponseEntity.ok(new SingleResultDto<>(userService.getPublicProfile(username)));
    }
}
