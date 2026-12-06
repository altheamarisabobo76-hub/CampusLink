package com.campuslink.dto;

import com.campuslink.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserSummary(
            Long id,
            String username,
            String email,
            String fullName,
            String role,
            String status,
            String phone,
            Integer failedLoginAttempts,
            LocalDateTime lastLoginAt,
            LocalDateTime createdAt
    ) {
        public static UserSummary from(User user) {
            return new UserSummary(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getFullName(),
                    user.getRole().getName().name(),
                    user.getStatus().name(),
                    user.getPhone(),
                    user.getFailedLoginAttempts(),
                    user.getLastLoginAt(),
                    user.getCreatedAt()
            );
        }
    }

    public record UserRequest(
            @NotBlank(message = "Username is required")
            @Size(min = 3, max = 50)
            @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Username contains invalid characters")
            String username,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
            @NotBlank(message = "Role is required") String role,
            @NotBlank(message = "Status is required") String status,
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String password,
            String phone
    ) {
    }

    public record RoleSummary(
            Long id,
            String name,
            String description,
            long userCount
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "New password is required") @Size(min = 8, max = 72) String newPassword
    ) {
    }

    public record StatusUpdateRequest(
            @NotBlank(message = "Status is required") String status
    ) {
    }
}
