package com.campuslink.service;

import com.campuslink.entity.ActivityLog;
import com.campuslink.entity.User;
import com.campuslink.repository.ActivityLogRepository;
import com.campuslink.security.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

@Service
public class ActivityLogService {

    private static final Logger log = LoggerFactory.getLogger(ActivityLogService.class);

    private final ActivityLogRepository activityLogRepository;
    private final CurrentUserService currentUserService;

    public ActivityLogService(ActivityLogRepository activityLogRepository,
                              CurrentUserService currentUserService) {
        this.activityLogRepository = activityLogRepository;
        this.currentUserService = currentUserService;
    }

    public void record(User user, String action, String entityType, Long entityId, String description) {
        try {
            ActivityLog entry = new ActivityLog();
            entry.setUser(user);
            entry.setAction(action);
            entry.setEntityType(entityType);
            entry.setEntityId(entityId);
            entry.setDescription(description);

            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                entry.setIpAddress(resolveClientIp(request));
                String userAgent = request.getHeader("User-Agent");
                entry.setUserAgent(userAgent != null && userAgent.length() > 250
                        ? userAgent.substring(0, 250) : userAgent);
            }
            activityLogRepository.save(entry);
        } catch (Exception ex) {
            log.warn("Unable to record activity log: {}", ex.getMessage());
        }
    }

    public void recordCurrent(String action, String entityType, Long entityId, String description) {
        try {
            record(currentUserService.requireCurrentUser(), action, entityType, entityId, description);
        } catch (Exception ex) {
            log.warn("Unable to resolve current user for activity log: {}", ex.getMessage());
        }
    }

    public java.util.List<ActivityLog> search(String q, String action, LocalDateTime from,
                                              LocalDateTime to, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 500);
        return activityLogRepository.search(blankToNull(q), blankToNull(action), from, to,
                PageRequest.of(0, safeLimit));
    }

    public java.util.List<ActivityLog> recent() {
        return activityLogRepository.findTop10ByOrderByCreatedAtDesc();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
