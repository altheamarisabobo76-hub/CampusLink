package com.campuslink.dto;

import com.campuslink.entity.Subject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class SubjectDtos {

    private SubjectDtos() {
    }

    public record SubjectRequest(
            @NotBlank(message = "Subject code is required") @Size(max = 20) String subjectCode,
            @NotBlank(message = "Subject name is required") @Size(max = 150) String subjectName,
            String description,
            @NotNull(message = "Units are required") @Min(1) @Max(12) Integer units,
            String program,
            String semester
    ) {
    }

    public record SubjectResponse(
            Long id,
            String subjectCode,
            String subjectName,
            String description,
            Integer units,
            String program,
            String semester,
            LocalDateTime createdAt
    ) {
        public static SubjectResponse from(Subject subject) {
            return new SubjectResponse(
                    subject.getId(),
                    subject.getSubjectCode(),
                    subject.getSubjectName(),
                    subject.getDescription(),
                    subject.getUnits(),
                    subject.getProgram(),
                    subject.getSemester(),
                    subject.getCreatedAt()
            );
        }
    }

    public record SubjectOption(
            Long id,
            String subjectCode,
            String subjectName,
            Integer units
    ) {
        public static SubjectOption from(Subject subject) {
            return new SubjectOption(subject.getId(), subject.getSubjectCode(), subject.getSubjectName(), subject.getUnits());
        }
    }
}
