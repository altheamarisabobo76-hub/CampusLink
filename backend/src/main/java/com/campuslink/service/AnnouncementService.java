package com.campuslink.service;

import com.campuslink.dto.AnnouncementDtos;
import com.campuslink.entity.Announcement;
import com.campuslink.entity.Schedule;
import com.campuslink.entity.User;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.AnnouncementRepository;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ScheduleService scheduleService;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;

    public AnnouncementService(AnnouncementRepository announcementRepository,
                               EnrollmentRepository enrollmentRepository,
                               ScheduleService scheduleService,
                               CurrentUserService currentUserService,
                               ActivityLogService activityLogService,
                               EventPublisher eventPublisher) {
        this.announcementRepository = announcementRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.scheduleService = scheduleService;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDtos.AnnouncementResponse> list(String q, String audience, String status) {
        User current = currentUserService.requireCurrentUser();
        Announcement.Audience audienceValue = parseAudience(audience);
        Announcement.Status statusValue = parseStatus(status);

        if (currentUserService.isStudent()) {
            List<AnnouncementDtos.AnnouncementResponse> visible = visibleForCurrentUser(200);
            return visible.stream()
                    .filter(a -> q == null || q.isBlank()
                            || a.title().toLowerCase().contains(q.trim().toLowerCase())
                            || a.content().toLowerCase().contains(q.trim().toLowerCase()))
                    .toList();
        }

        Long authorId = currentUserService.isInstructor() ? current.getId() : null;
        return announcementRepository.search(blankToNull(q), audienceValue, statusValue, authorId)
                .stream()
                .map(a -> AnnouncementDtos.AnnouncementResponse.from(a,
                        currentUserService.isAcademicAdmin() || a.getAuthor().getId().equals(current.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDtos.AnnouncementResponse> visible(Integer limit) {
        return visibleForCurrentUser(limit == null ? 20 : limit);
    }

    @Transactional(readOnly = true)
    public AnnouncementDtos.AnnouncementResponse get(Long id) {
        Announcement announcement = findAnnouncement(id);
        boolean editable = currentUserService.isAcademicAdmin()
                || announcement.getAuthor().getId().equals(currentUserService.getUserId());
        if (currentUserService.isStudent()) {
            if (announcement.getStatus() != Announcement.Status.PUBLISHED) {
                throw new ResourceNotFoundException("Announcement not found.");
            }
            if (announcement.getSchedule() != null
                    && !enrollmentRepository.existsByStudentUserIdAndScheduleId(
                    currentUserService.getUserId(), announcement.getSchedule().getId())) {
                throw new AccessDeniedException("This announcement is not available to you.");
            }
        }
        return AnnouncementDtos.AnnouncementResponse.from(announcement, editable);
    }

    @Transactional
    public AnnouncementDtos.AnnouncementResponse create(AnnouncementDtos.AnnouncementRequest request) {
        User author = currentUserService.requireCurrentUser();
        Schedule schedule = resolveSchedule(request.scheduleId());
        Announcement announcement = new Announcement();
        announcement.setAuthor(author);
        announcement.setSchedule(schedule);
        applyFields(announcement, request);

        boolean publish = announcement.getStatus() == Announcement.Status.PUBLISHED;
        if (publish) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        announcementRepository.save(announcement);

        activityLogService.recordCurrent("ANNOUNCEMENT_CREATE", "Announcement", announcement.getId(),
                "Created announcement '" + announcement.getTitle() + "'");
        if (publish) {
            publishEvent("announcement.created", announcement, author);
        }
        return AnnouncementDtos.AnnouncementResponse.from(announcement, true);
    }

    @Transactional
    public AnnouncementDtos.AnnouncementResponse update(Long id, AnnouncementDtos.AnnouncementRequest request) {
        Announcement announcement = findAnnouncement(id);
        User current = currentUserService.requireCurrentUser();
        if (!currentUserService.isAcademicAdmin() && !announcement.getAuthor().getId().equals(current.getId())) {
            throw new AccessDeniedException("You can only edit announcements that you authored.");
        }
        Announcement.Status previousStatus = announcement.getStatus();
        Schedule schedule = resolveSchedule(request.scheduleId());
        announcement.setSchedule(schedule);
        applyFields(announcement, request);

        if (announcement.getStatus() == Announcement.Status.PUBLISHED
                && announcement.getPublishedAt() == null) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        announcementRepository.save(announcement);

        activityLogService.recordCurrent("ANNOUNCEMENT_UPDATE", "Announcement", announcement.getId(),
                "Updated announcement '" + announcement.getTitle() + "'");
        if (announcement.getStatus() == Announcement.Status.PUBLISHED) {
            publishEvent(previousStatus == Announcement.Status.PUBLISHED
                    ? "announcement.updated" : "announcement.created", announcement, current);
        }
        return AnnouncementDtos.AnnouncementResponse.from(announcement, true);
    }

    @Transactional
    public void delete(Long id) {
        Announcement announcement = findAnnouncement(id);
        User current = currentUserService.requireCurrentUser();
        if (!currentUserService.isAcademicAdmin() && !announcement.getAuthor().getId().equals(current.getId())) {
            throw new AccessDeniedException("You can only delete announcements that you authored.");
        }
        announcementRepository.delete(announcement);
        activityLogService.recordCurrent("ANNOUNCEMENT_DELETE", "Announcement", id,
                "Deleted announcement '" + announcement.getTitle() + "'");
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDtos.AnnouncementResponse> visibleForCurrentUser(int limit) {
        User current = currentUserService.requireCurrentUser();
        List<Announcement.Audience> audiences = new ArrayList<>();
        audiences.add(Announcement.Audience.ALL);
        if (currentUserService.isStudent()) {
            audiences.add(Announcement.Audience.STUDENTS);
        } else if (currentUserService.isInstructor()) {
            audiences.add(Announcement.Audience.INSTRUCTORS);
        } else {
            audiences.add(Announcement.Audience.ADMINS);
        }

        Set<Long> seen = new LinkedHashSet<>();
        List<Announcement> announcements = new ArrayList<>(
                announcementRepository.findVisible(Announcement.Status.PUBLISHED, audiences));
        if (currentUserService.isInstructor()) {
            announcements.addAll(announcementRepository.search(null, null,
                    Announcement.Status.PUBLISHED, current.getId()));
        }

        List<AnnouncementDtos.AnnouncementResponse> responses = new ArrayList<>();
        for (Announcement announcement : announcements) {
            if (announcement.getExpiresAt() != null
                    && announcement.getExpiresAt().isBefore(LocalDateTime.now())) {
                continue;
            }
            if (currentUserService.isStudent() && announcement.getSchedule() != null) {
                boolean enrolled = enrollmentRepository.existsByStudentUserIdAndScheduleId(
                        current.getId(), announcement.getSchedule().getId());
                if (!enrolled) {
                    continue;
                }
            }
            if (!seen.add(announcement.getId())) {
                continue;
            }
            responses.add(AnnouncementDtos.AnnouncementResponse.from(announcement,
                    currentUserService.isAcademicAdmin() || announcement.getAuthor().getId().equals(current.getId())));
            if (responses.size() >= limit) {
                break;
            }
        }
        responses.sort(Comparator.comparing(AnnouncementDtos.AnnouncementResponse::createdAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return responses;
    }

    private List<AnnouncementDtos.AnnouncementResponse> toResponses(List<Announcement> announcements,
                                                                    User current) {
        return announcements.stream()
                .map(a -> AnnouncementDtos.AnnouncementResponse.from(a,
                        currentUserService.isAcademicAdmin() || a.getAuthor().getId().equals(current.getId())))
                .toList();
    }

    private void applyFields(Announcement announcement, AnnouncementDtos.AnnouncementRequest request) {
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content().trim());
        announcement.setTargetAudience(request.targetAudience());
        announcement.setPriority(request.priority());
        announcement.setStatus(request.status() == null ? Announcement.Status.PUBLISHED : request.status());
        announcement.setExpiresAt(request.expiresAt());
    }

    private Schedule resolveSchedule(Long scheduleId) {
        if (scheduleId == null) {
            return null;
        }
        Schedule schedule = scheduleService.findSchedule(scheduleId);
        if (currentUserService.isInstructor()) {
            scheduleService.assertInstructorOwns(schedule);
        }
        return schedule;
    }

    private void publishEvent(String type, Announcement announcement, User author) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("announcementId", announcement.getId());
        data.put("title", announcement.getTitle());
        data.put("content", announcement.getContent());
        data.put("targetAudience", announcement.getTargetAudience().name());
        data.put("priority", announcement.getPriority().name());
        data.put("status", announcement.getStatus().name());
        data.put("authorUserId", author.getId());
        data.put("postedBy", author.getFullName());
        if (announcement.getSchedule() != null) {
            data.put("scheduleId", announcement.getSchedule().getId());
            data.put("subjectCode", announcement.getSchedule().getSubject().getSubjectCode());
            data.put("section", announcement.getSchedule().getSection());
        }
        eventPublisher.publish(type, data);
    }

    @Transactional(readOnly = true)
    public Announcement findAnnouncement(Long id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found."));
    }

    private Announcement.Audience parseAudience(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Announcement.Audience.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid announcement audience.");
        }
    }

    private Announcement.Status parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Announcement.Status.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid announcement status.");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
