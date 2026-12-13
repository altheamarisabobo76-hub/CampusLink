package com.campuslink.messaging;

import com.campuslink.entity.Announcement;
import com.campuslink.entity.Role;
import com.campuslink.entity.User;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.UserRepository;
import com.campuslink.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EventProcessor {

    private static final Logger log = LoggerFactory.getLogger(EventProcessor.class);

    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;

    public EventProcessor(NotificationService notificationService,
                          UserRepository userRepository,
                          EnrollmentRepository enrollmentRepository) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional
    public void process(EventEnvelope event) {
        if (event == null || event.eventType() == null) {
            return;
        }
        Map<String, Object> data = event.data() != null ? event.data() : Map.of();
        switch (event.eventType()) {
            case "grade.posted" -> notifyGrade(data, event.eventType());
            case "grade.updated" -> notifyGrade(data, event.eventType());
            case "attendance.submitted" -> notifyAttendance(data, event.eventType());
            case "attendance.updated" -> notifyAttendance(data, event.eventType());
            case "announcement.created" -> notifyAnnouncement(event, data);
            case "announcement.updated" -> notifyAnnouncement(event, data);
            case "schedule.updated" -> notifyScheduleUpdate(data);
            case "enrollment.created" -> notifyEnrollment(data);
            case "enrollment.bulk-created" -> notifyBulkEnrollment(data);
            case "enrollment.updated" -> notifyEnrollmentUpdated(data);
            case "enrollment.removed" -> notifyEnrollmentRemoved(data);
            case "student.registered" -> notifyRegistration(data);
            case "user.login" -> log.debug("Login event consumed: {}", event.eventId());
            default -> log.debug("No notification handler for event type: {}", event.eventType());
        }
    }

    private void notifyGrade(Map<String, Object> data, String type) {
        Long studentUserId = asLong(data.get("studentUserId"));
        if (studentUserId == null) {
            return;
        }
        User student = userRepository.findById(studentUserId).orElse(null);
        if (student == null) {
            return;
        }
        String subject = asString(data.get("subjectCode"));
        String rating = asString(data.get("gradeLabel"));
        if (rating == null) {
            rating = asString(data.get("finalRating"));
        }
        String remarks = asString(data.get("remarks"));
        String verb = "grade.updated".equals(type) ? "updated" : "posted";
        String title;
        String message;
        if ("INCOMPLETE".equals(remarks)) {
            title = "Incomplete grade (INC)";
            message = "Your grade in " + subject + " has been " + verb
                    + " as INC (incomplete). Contact your instructor for the completion requirements.";
        } else if ("DROPPED".equals(remarks)) {
            title = "Subject dropped (DRP)";
            message = "Your grade in " + subject + " has been " + verb
                    + " as DRP (dropped). You have been removed from the active class roster.";
        } else {
            title = "Grade " + verb;
            message = "Your grade in " + subject + " has been " + verb
                    + (rating != null ? ". Final rating: " + rating : ".")
                    + " Open the Grades page for details.";
        }
        notificationService.create(student, title, message, type, "GRADE", asLong(data.get("gradeRecordId")));
    }

    private void notifyAttendance(Map<String, Object> data, String type) {
        Long studentUserId = asLong(data.get("studentUserId"));
        if (studentUserId == null) {
            return;
        }
        User student = userRepository.findById(studentUserId).orElse(null);
        if (student == null) {
            return;
        }
        String status = asString(data.get("status"));
        String subject = asString(data.get("subjectCode"));
        String date = asString(data.get("date"));
        String title = "attendance.updated".equals(type) ? "Attendance updated" : "Attendance recorded";
        String message = "Your attendance in " + subject + " on " + date + " was recorded as "
                + status + ".";
        notificationService.create(student, title, message, type, "ATTENDANCE", asLong(data.get("attendanceId")));
    }

    private void notifyAnnouncement(EventEnvelope event, Map<String, Object> data) {
        String audienceValue = asString(data.get("targetAudience"));
        Long scheduleId = asLong(data.get("scheduleId"));
        Long authorId = asLong(data.get("authorUserId"));
        String title = asString(data.get("title"));
        String content = asString(data.get("content"));
        if (title == null) {
            return;
        }
        String message = content == null ? "A new announcement has been published."
                : (content.length() > 350 ? content.substring(0, 350) + "..." : content);
        Long announcementId = asLong(data.get("announcementId"));

        List<User> recipients = new ArrayList<>();
        if (scheduleId != null) {
            List<Long> userIds = enrollmentRepository.findStudentUserIdsBySchedule(scheduleId);
            recipients.addAll(userRepository.findAllById(userIds));
        } else if (audienceValue != null) {
            try {
                Announcement.Audience audience = Announcement.Audience.valueOf(audienceValue);
                switch (audience) {
                    case ALL -> recipients.addAll(userRepository.findByStatus(User.Status.ACTIVE));
                    case STUDENTS -> recipients.addAll(
                            userRepository.findByRole_NameAndStatus(Role.RoleName.STUDENT, User.Status.ACTIVE));
                    case INSTRUCTORS -> recipients.addAll(
                            userRepository.findByRole_NameAndStatus(Role.RoleName.INSTRUCTOR, User.Status.ACTIVE));
                    case ADMINS -> {
                        recipients.addAll(userRepository.findByRole_NameAndStatus(Role.RoleName.ADMIN, User.Status.ACTIVE));
                        recipients.addAll(userRepository.findByRole_NameAndStatus(Role.RoleName.SYSTEM_ADMIN, User.Status.ACTIVE));
                    }
                }
            } catch (IllegalArgumentException ignored) {
                recipients.addAll(userRepository.findByStatus(User.Status.ACTIVE));
            }
        }
        notificationService.createForUsers(recipients, title, message,
                event.eventType(), "ANNOUNCEMENT", announcementId, authorId);
    }

    private void notifyScheduleUpdate(Map<String, Object> data) {
        Long scheduleId = asLong(data.get("scheduleId"));
        if (scheduleId == null) {
            return;
        }
        List<Long> userIds = enrollmentRepository.findStudentUserIdsBySchedule(scheduleId);
        List<User> recipients = userRepository.findAllById(userIds);
        String subject = asString(data.get("subjectCode"));
        String section = asString(data.get("section"));
        String day = asString(data.get("dayOfWeek"));
        String start = asString(data.get("startTime"));
        String end = asString(data.get("endTime"));
        String room = asString(data.get("roomName"));
        String title = "Class schedule updated";
        String message = subject + " (" + section + ") now meets every " + day + " from "
                + start + " to " + end + " in " + room + ".";
        notificationService.createForUsers(recipients, title, message, "schedule.updated",
                "SCHEDULE", scheduleId, null);
    }

    private void notifyEnrollment(Map<String, Object> data) {
        Long studentUserId = asLong(data.get("studentUserId"));
        if (studentUserId == null) {
            return;
        }
        User student = userRepository.findById(studentUserId).orElse(null);
        if (student == null) {
            return;
        }
        String subject = asString(data.get("subjectCode"));
        String subjectName = asString(data.get("subjectName"));
        String section = asString(data.get("section"));
        String title = "Enrollment confirmed";
        String message = "You are enrolled in " + subject + " - " + subjectName + " (" + section + ").";
        notificationService.create(student, title, message, "enrollment.created",
                "ENROLLMENT", asLong(data.get("enrollmentId")));
    }

    private void notifyBulkEnrollment(Map<String, Object> data) {
        Long studentUserId = asLong(data.get("studentUserId"));
        if (studentUserId == null) {
            return;
        }
        User student = userRepository.findById(studentUserId).orElse(null);
        if (student == null) {
            return;
        }
        int count = asInt(data.get("count"), 0);
        int units = asInt(data.get("totalUnits"), 0);
        String codes = asString(data.get("subjectCodes"));
        String term = term(data);
        String title = count == 1 ? "Enrollment confirmed" : count + " subjects assigned";
        String message = "You have been enrolled in " + count + (count == 1 ? " subject" : " subjects")
                + " (" + units + " units)" + (term.isEmpty() ? "" : " for " + term)
                + (codes == null || codes.isEmpty() ? "." : ": " + codes + ".")
                + " Open My Enrollments to view your class schedule.";
        notificationService.create(student, title, message, "enrollment.bulk-created",
                "ENROLLMENT", firstEnrollmentId(data));
    }

    private void notifyEnrollmentUpdated(Map<String, Object> data) {
        Long studentUserId = asLong(data.get("studentUserId"));
        if (studentUserId == null) {
            return;
        }
        User student = userRepository.findById(studentUserId).orElse(null);
        if (student == null) {
            return;
        }
        String subject = asString(data.get("subjectCode"));
        String section = asString(data.get("section"));
        String status = asString(data.get("status"));
        String day = asString(data.get("dayOfWeek"));
        String start = asString(data.get("startTime"));
        String end = asString(data.get("endTime"));
        String room = asString(data.get("roomName"));
        String instructor = asString(data.get("instructorName"));
        String message = "Your enrollment in " + subject + " (" + section + ") was updated."
                + (status != null ? " Status: " + status + "." : "")
                + (day != null ? " Schedule: " + day + " " + start + "–" + end + ", " + room
                + (instructor != null ? ", " + instructor : "") + "." : "");
        notificationService.create(student, "Enrollment updated", message, "enrollment.updated",
                "ENROLLMENT", asLong(data.get("enrollmentId")));
    }

    private void notifyEnrollmentRemoved(Map<String, Object> data) {
        Long studentUserId = asLong(data.get("studentUserId"));
        if (studentUserId == null) {
            return;
        }
        User student = userRepository.findById(studentUserId).orElse(null);
        if (student == null) {
            return;
        }
        String subject = asString(data.get("subjectCode"));
        String section = asString(data.get("section"));
        notificationService.create(student, "Enrollment removed",
                "Your enrollment in " + subject + " (" + section + ") has been removed. "
                        + "Contact the registrar if this was unexpected.",
                "enrollment.removed", "ENROLLMENT", asLong(data.get("enrollmentId")));
    }

    private String term(Map<String, Object> data) {
        String semester = asString(data.get("semester"));
        String academicYear = asString(data.get("academicYear"));
        if (semester == null || semester.isEmpty()) {
            return academicYear == null ? "" : academicYear;
        }
        return academicYear == null || academicYear.isEmpty() ? semester : semester + " " + academicYear;
    }

    private Long firstEnrollmentId(Map<String, Object> data) {
        Object value = data.get("enrollmentIds");
        if (value instanceof List<?> list && !list.isEmpty()) {
            return asLong(list.get(0));
        }
        return asLong(data.get("enrollmentId"));
    }

    private int asInt(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? fallback : Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private void notifyRegistration(Map<String, Object> data) {        Long userId = asLong(data.get("userId"));
        if (userId == null) {
            return;
        }
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        notificationService.create(user, "Welcome to CampusLink",
                "Your CampusLink student account has been created. You can now view your schedule, "
                        + "attendance, grades, and campus announcements.",
                "student.registered", "USER", userId);
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }
}
