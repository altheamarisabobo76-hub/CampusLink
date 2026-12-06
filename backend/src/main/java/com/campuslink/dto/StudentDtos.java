package com.campuslink.dto;

import com.campuslink.entity.Student;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class StudentDtos {

    private StudentDtos() {
    }

    public record StudentRequest(
            @NotBlank(message = "Student number is required") @Size(max = 30) String studentNumber,
            @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
            @NotBlank(message = "Username is required") @Size(min = 3, max = 50) String username,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String password,
            @NotBlank(message = "Program is required") String program,
            @NotNull(message = "Year level is required") @Min(1) @Max(6) Integer yearLevel,
            String section,
            LocalDate dateOfBirth,
            String gender,
            String address,
            String guardianName,
            String guardianPhone,
            String phone,
            String enrollmentStatus,
            String status
    ) {
    }

    public record StudentResponse(
            Long id,
            Long userId,
            String studentNumber,
            String fullName,
            String username,
            String email,
            String phone,
            String accountStatus,
            String program,
            Integer yearLevel,
            String section,
            LocalDate dateOfBirth,
            String gender,
            String address,
            String guardianName,
            String guardianPhone,
            String enrollmentStatus,
            LocalDateTime createdAt
    ) {
        public static StudentResponse from(Student student) {
            return new StudentResponse(
                    student.getId(),
                    student.getUser().getId(),
                    student.getStudentNumber(),
                    student.getUser().getFullName(),
                    student.getUser().getUsername(),
                    student.getUser().getEmail(),
                    student.getUser().getPhone(),
                    student.getUser().getStatus().name(),
                    student.getProgram(),
                    student.getYearLevel(),
                    student.getSection(),
                    student.getDateOfBirth(),
                    student.getGender(),
                    student.getAddress(),
                    student.getGuardianName(),
                    student.getGuardianPhone(),
                    student.getEnrollmentStatus().name(),
                    student.getCreatedAt()
            );
        }
    }

    public record StudentOption(
            Long id,
            String studentNumber,
            String fullName,
            String program,
            Integer yearLevel,
            String section,
            String status
    ) {
        public static StudentOption from(Student student) {
            return new StudentOption(
                    student.getId(),
                    student.getStudentNumber(),
                    student.getUser().getFullName(),
                    student.getProgram(),
                    student.getYearLevel(),
                    student.getSection(),
                    student.getEnrollmentStatus().name()
            );
        }
    }
}
