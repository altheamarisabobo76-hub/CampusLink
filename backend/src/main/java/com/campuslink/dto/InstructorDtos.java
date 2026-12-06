package com.campuslink.dto;

import com.campuslink.entity.Instructor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class InstructorDtos {

    private InstructorDtos() {
    }

    public record InstructorRequest(
            @NotBlank(message = "Employee number is required") @Size(max = 30) String employeeNumber,
            @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
            @NotBlank(message = "Username is required") @Size(min = 3, max = 50) String username,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String password,
            @NotBlank(message = "Department is required") String department,
            String position,
            String specialization,
            LocalDate hireDate,
            String office,
            String phone,
            String status
    ) {
    }

    public record InstructorResponse(
            Long id,
            Long userId,
            String employeeNumber,
            String fullName,
            String username,
            String email,
            String phone,
            String accountStatus,
            String department,
            String position,
            String specialization,
            LocalDate hireDate,
            String office,
            LocalDateTime createdAt
    ) {
        public static InstructorResponse from(Instructor instructor) {
            return new InstructorResponse(
                    instructor.getId(),
                    instructor.getUser().getId(),
                    instructor.getEmployeeNumber(),
                    instructor.getUser().getFullName(),
                    instructor.getUser().getUsername(),
                    instructor.getUser().getEmail(),
                    instructor.getUser().getPhone(),
                    instructor.getUser().getStatus().name(),
                    instructor.getDepartment(),
                    instructor.getPosition(),
                    instructor.getSpecialization(),
                    instructor.getHireDate(),
                    instructor.getOffice(),
                    instructor.getCreatedAt()
            );
        }
    }

    public record InstructorOption(
            Long id,
            String employeeNumber,
            String fullName,
            String department
    ) {
        public static InstructorOption from(Instructor instructor) {
            return new InstructorOption(
                    instructor.getId(),
                    instructor.getEmployeeNumber(),
                    instructor.getUser().getFullName(),
                    instructor.getDepartment()
            );
        }
    }
}
