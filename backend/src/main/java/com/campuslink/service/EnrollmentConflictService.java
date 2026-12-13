package com.campuslink.service;

import com.campuslink.entity.User;
import com.campuslink.security.CurrentUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists conflict feedback outside the enrollment transaction, so the
 * notification and audit entry survive even though the enrollment is rejected.
 */
@Service
public class EnrollmentConflictService {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentConflictService.class);

    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final CurrentUserService currentUserService;

    public EnrollmentConflictService(NotificationService notificationService,
                                     ActivityLogService activityLogService,
                                     CurrentUserService currentUserService) {
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.currentUserService = currentUserService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String message) {
        try {
            User user = currentUserService.requireCurrentUser();
            notificationService.create(user, "Enrollment conflict detected", message,
                    "enrollment.conflict", "ENROLLMENT", null);
            activityLogService.record(user, "ENROLLMENT_CONFLICT", "Enrollment", null, message);
        } catch (RuntimeException ex) {
            log.warn("Unable to record enrollment conflict: {}", ex.getMessage());
        }
    }
}
