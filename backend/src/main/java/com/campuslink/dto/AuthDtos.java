package com.campuslink.dto;

import com.campuslink.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Username or email is required") String username,
            @NotBlank(message = "Password is required") String password,
            String role
    ) {
    }

    public record SessionUser(
            Long id,
            String username,
            String email,
            String fullName,
            String role,
            String status,
            String phone,
            String profilePhoto,
            Long studentId,
            Long instructorId,
            String studentNumber,
            String employeeNumber,
            String program,
            String section
    ) {
        public static SessionUser from(User user, Long studentId, Long instructorId,
                                       String studentNumber, String employeeNumber,
                                       String program, String section) {
            return new SessionUser(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getFullName(),
                    user.getRole().getName().name(),
                    user.getStatus().name(),
                    user.getPhone(),
                    user.getProfilePhoto(),
                    studentId,
                    instructorId,
                    studentNumber,
                    employeeNumber,
                    program,
                    section
            );
        }
    }

    public record LoginResponse(
            String token,
            String tokenType,
            long expiresIn,
            SessionUser user
    ) {
    }

    public record RegisterRequest(
            String role,
            // Student fields
            String studentNumber,
            @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
            @NotBlank(message = "Username is required")
            @Size(min = 3, max = 50)
            @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Username contains invalid characters")
            String username,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required") @Size(min = 8, max = 72) String password,
            String program,
            Integer yearLevel,
            String section,
            String phone,
            // Instructor fields
            String employeeNumber,
            String department,
            String position,
            String specialization,
            java.time.LocalDate hireDate,
            String office
    ) {
    }

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email
    ) {
    }

    public record ForgotPasswordResponse(
            String message,
            String resetToken
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Reset token is required") String token,
            @NotBlank(message = "New password is required") @Size(min = 8, max = 72) String newPassword
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required") @Size(min = 8, max = 72) String newPassword
    ) {
    }

    public record ProfileUpdateRequest(
            @Size(max = 120) String fullName,
            @Email(message = "Enter a valid email") String email,
            @Size(max = 30) String phone,
            @Size(max = 400_000, message = "Profile photo is too large") String profilePhoto,
            @Size(max = 255) String address,
            @Size(max = 120) String guardianName,
            @Size(max = 30) String guardianPhone,
            @Size(max = 150) String specialization,
            @Size(max = 100) String office
    ) {
    }
}
