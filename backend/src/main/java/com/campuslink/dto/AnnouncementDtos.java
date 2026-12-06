package com.campuslink.dto;

import com.campuslink.entity.Announcement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AnnouncementDtos {

    private AnnouncementDtos() {
    }

    public record AnnouncementRequest(
            @NotBlank(message = "Title is required") @Size(max = 180) String title,
            @NotBlank(message = "Content is required") String content,
            @NotNull(message = "Target audience is required") Announcement.Audience targetAudience,
            @NotNull(message = "Priority is required") Announcement.Priority priority,
            Announcement.Status status,
            Long scheduleId,
            LocalDateTime expiresAt
    ) {
    }

    public record AnnouncementResponse(
            Long id,
            String title,
            String content,
            String targetAudience,
            String priority,
            String status,
            Long authorId,
            String authorName,
            String authorRole,
            Long scheduleId,
            String subjectCode,
            String subjectName,
            String section,
            LocalDateTime publishedAt,
            LocalDateTime expiresAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            boolean editable
    ) {
        public static AnnouncementResponse from(Announcement announcement, boolean editable) {
            return new AnnouncementResponse(
                    announcement.getId(),
                    announcement.getTitle(),
                    announcement.getContent(),
                    announcement.getTargetAudience().name(),
                    announcement.getPriority().name(),
                    announcement.getStatus().name(),
                    announcement.getAuthor().getId(),
                    announcement.getAuthor().getFullName(),
                    announcement.getAuthor().getRole().getName().name(),
                    announcement.getSchedule() != null ? announcement.getSchedule().getId() : null,
                    announcement.getSchedule() != null ? announcement.getSchedule().getSubject().getSubjectCode() : null,
                    announcement.getSchedule() != null ? announcement.getSchedule().getSubject().getSubjectName() : null,
                    announcement.getSchedule() != null ? announcement.getSchedule().getSection() : null,
                    announcement.getPublishedAt(),
                    announcement.getExpiresAt(),
                    announcement.getCreatedAt(),
                    announcement.getUpdatedAt(),
                    editable
            );
        }
    }
}
