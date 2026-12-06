package com.campuslink.service;

import com.campuslink.dto.NotificationDtos;
import com.campuslink.entity.Notification;
import com.campuslink.entity.Role;
import com.campuslink.entity.User;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.repository.NotificationRepository;
import com.campuslink.repository.UserRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               CurrentUserService currentUserService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public Notification create(User user, String title, String message, String type,
                               String referenceType, Long referenceId) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setReferenceType(referenceType);
        notification.setReferenceId(referenceId);
        return notificationRepository.save(notification);
    }

    @Transactional
    public int createForUsers(Collection<User> users, String title, String message, String type,
                              String referenceType, Long referenceId, Long excludeUserId) {
        Set<Long> seen = new LinkedHashSet<>();
        int created = 0;
        for (User user : users) {
            if (user == null || (excludeUserId != null && excludeUserId.equals(user.getId()))) {
                continue;
            }
            if (seen.add(user.getId())) {
                create(user, title, message, type, referenceType, referenceId);
                created++;
            }
        }
        return created;
    }

    @Transactional
    public int notifyRole(Role.RoleName roleName, String title, String message, String type,
                          String referenceType, Long referenceId, Long excludeUserId) {
        List<User> users = userRepository.findByRole_NameAndStatus(roleName, User.Status.ACTIVE);
        return createForUsers(users, title, message, type, referenceType, referenceId, excludeUserId);
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.NotificationResponse> myNotifications() {
        Long userId = currentUserService.getUserId();
        return notificationRepository.findTop100ByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(NotificationDtos.NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public NotificationDtos.UnreadCountResponse unreadCount() {
        return new NotificationDtos.UnreadCountResponse(
                notificationRepository.countByUserIdAndReadFalse(currentUserService.getUserId()));
    }

    @Transactional
    public NotificationDtos.NotificationResponse markRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(currentUserService.getUserId())) {
            throw new org.springframework.security.access.AccessDeniedException("You can only update your own notifications.");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
        return NotificationDtos.NotificationResponse.from(notification);
    }

    @Transactional
    public NotificationDtos.UnreadCountResponse markAllRead() {
        notificationRepository.markAllRead(currentUserService.getUserId());
        return unreadCount();
    }

    @Transactional
    public void delete(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(currentUserService.getUserId())) {
            throw new org.springframework.security.access.AccessDeniedException("You can only delete your own notifications.");
        }
        notificationRepository.delete(notification);
    }
}
