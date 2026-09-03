package com.pushprajjaiswal.fittracker.user.controller;

import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import com.pushprajjaiswal.fittracker.user.dto.UserResponse;
import com.pushprajjaiswal.fittracker.user.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(
            @AuthenticationPrincipal JwtUserPrincipal principal) {
        UserResponse response = userService.getCurrentUser(principal.userId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
