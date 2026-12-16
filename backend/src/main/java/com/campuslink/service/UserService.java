package com.campuslink.service;

import com.campuslink.dto.UserDtos;
import com.campuslink.entity.Role;
import com.campuslink.entity.User;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.repository.ActivityLogRepository;
import com.campuslink.repository.AnnouncementRepository;
import com.campuslink.repository.InstructorRepository;
import com.campuslink.repository.NotificationRepository;
import com.campuslink.repository.PasswordResetTokenRepository;
import com.campuslink.repository.RoleRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.repository.UserRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentRepository studentRepository;
    private final InstructorRepository instructorRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       StudentRepository studentRepository,
                       InstructorRepository instructorRepository,
                       AnnouncementRepository announcementRepository,
                       NotificationRepository notificationRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       ActivityLogRepository activityLogRepository,
                       PasswordEncoder passwordEncoder,
                       CurrentUserService currentUserService,
                       ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentRepository = studentRepository;
        this.instructorRepository = instructorRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<UserDtos.UserSummary> list(String q, String role, String status) {
        Role.RoleName roleValue = parseRoleFilter(role);
        // Student accounts are managed via Student Management, not User Accounts.
        if (roleValue == Role.RoleName.STUDENT) {
            return List.of();
        }
        User.Status statusValue = parseStatus(status);
        return userRepository.search(blankToNull(q), roleValue, statusValue).stream()
                .filter(u -> u.getRole() != null && u.getRole().getName() != Role.RoleName.STUDENT)
                .map(UserDtos.UserSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public UserDtos.UserSummary get(Long id) {
        return UserDtos.UserSummary.from(findUser(id));
    }

    @Transactional(readOnly = true)
    public List<UserDtos.RoleSummary> roles() {
        return roleRepository.findAll().stream()
                .filter(role -> role.getName() != Role.RoleName.STUDENT)
                .sorted((a, b) -> a.getName().compareTo(b.getName()))
                .map(role -> new UserDtos.RoleSummary(role.getId(), role.getName().name(),
                        role.getDescription(), userRepository.countByRole_Name(role.getName())))
                .toList();
    }

    @Transactional
    public UserDtos.UserSummary create(UserDtos.UserRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new BadRequestException("A password is required when creating a user account.");
        }
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new BadRequestException("Username already exists.");
        }
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new BadRequestException("Email already exists.");
        }
        Role.RoleName parsedRole = parseRole(request.role());
        if (parsedRole == Role.RoleName.STUDENT) {
            throw new BadRequestException("Student accounts are managed from Student Management.");
        }
        Role role = roleRepository.findByName(parsedRole)
                .orElseThrow(() -> new BadRequestException("Selected role does not exist."));

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setFullName(request.fullName().trim());
        user.setRole(role);
        user.setStatus(parseStatus(request.status()) == null ? User.Status.ACTIVE : parseStatus(request.status()));
        user.setPhone(request.phone());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);

        activityLogService.recordCurrent("USER_CREATE", "User", user.getId(),
                "Created " + user.getRole().getName().name() + " account '" + user.getUsername() + "'");
        return UserDtos.UserSummary.from(user);
    }

    @Transactional
    public UserDtos.UserSummary update(Long id, UserDtos.UserRequest request) {
        User user = findUser(id);
        Role.RoleName requestedRole = parseRole(request.role());
        if (requestedRole == Role.RoleName.STUDENT) {
            throw new BadRequestException("Student accounts are managed from Student Management.");
        }
        if (user.getRole().getName() == Role.RoleName.STUDENT) {
            throw new BadRequestException("Student accounts cannot be managed from User Accounts.");
        }
        User.Status requestedStatus = parseStatus(request.status());

        if (user.getId().equals(currentUserService.getUserId()) && requestedRole != user.getRole().getName()) {
            throw new BadRequestException("You cannot change your own role.");
        }
        if (user.getId().equals(currentUserService.getUserId())
                && requestedStatus != null && requestedStatus != User.Status.ACTIVE) {
            throw new BadRequestException("You cannot deactivate or lock your own account.");
        }
        if (user.getRole().getName() == Role.RoleName.SYSTEM_ADMIN
                && requestedRole != Role.RoleName.SYSTEM_ADMIN
                && userRepository.countByRole_Name(Role.RoleName.SYSTEM_ADMIN) <= 1) {
            throw new BadRequestException("At least one system administrator account must remain.");
        }

        if (studentRepository.existsByUserId(id) && requestedRole != Role.RoleName.STUDENT) {
            throw new BadRequestException("This account is linked to a student profile and must keep the STUDENT role.");
        }
        if (instructorRepository.existsByUserId(id) && requestedRole != Role.RoleName.INSTRUCTOR) {
            throw new BadRequestException("This account is linked to an instructor profile and must keep the INSTRUCTOR role.");
        }

        if (!user.getUsername().equalsIgnoreCase(request.username().trim())) {
            userRepository.findByUsername(request.username().trim()).ifPresent(existing -> {
                throw new BadRequestException("Username already exists.");
            });
            user.setUsername(request.username().trim());
        }
        if (!user.getEmail().equalsIgnoreCase(request.email().trim())) {
            userRepository.findByEmail(request.email().trim().toLowerCase()).ifPresent(existing -> {
                throw new BadRequestException("Email already exists.");
            });
            user.setEmail(request.email().trim().toLowerCase());
        }
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setRole(roleRepository.findByName(requestedRole)
                .orElseThrow(() -> new BadRequestException("Selected role does not exist.")));
        if (requestedStatus != null) {
            user.setStatus(requestedStatus);
            if (requestedStatus == User.Status.ACTIVE) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(null);
            }
        }
        if (request.password() != null && !request.password().isBlank()) {
            if (request.password().length() < 8) {
                throw new BadRequestException("Password must be at least 8 characters.");
            }
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        userRepository.save(user);

        activityLogService.recordCurrent("USER_UPDATE", "User", user.getId(),
                "Updated account '" + user.getUsername() + "'");
        return UserDtos.UserSummary.from(user);
    }

    @Transactional
    public UserDtos.UserSummary updateStatus(Long id, UserDtos.StatusUpdateRequest request) {
        User user = findUser(id);
        User.Status status = parseStatus(request.status());
        if (status == null) {
            throw new BadRequestException("Invalid account status.");
        }
        if (user.getId().equals(currentUserService.getUserId()) && status != User.Status.ACTIVE) {
            throw new BadRequestException("You cannot deactivate or lock your own account.");
        }
        user.setStatus(status);
        if (status == User.Status.ACTIVE) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        userRepository.save(user);
        activityLogService.recordCurrent("USER_STATUS_UPDATE", "User", user.getId(),
                "Changed account status for '" + user.getUsername() + "' to " + status.name());
        return UserDtos.UserSummary.from(user);
    }

    @Transactional
    public void resetPassword(Long id, UserDtos.ResetPasswordRequest request) {
        User user = findUser(id);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        if (user.getStatus() == User.Status.LOCKED) {
            user.setStatus(User.Status.ACTIVE);
        }
        userRepository.save(user);
        activityLogService.recordCurrent("USER_PASSWORD_RESET", "User", user.getId(),
                "Reset password for account '" + user.getUsername() + "'");
    }

    @Transactional
    public void delete(Long id) {
        User user = findUser(id);
        if (user.getRole().getName() == Role.RoleName.STUDENT) {
            throw new BadRequestException("Student accounts are managed from Student Management.");
        }
        if (user.getId().equals(currentUserService.getUserId())) {
            throw new BadRequestException("You cannot delete your own account.");
        }
        if (studentRepository.existsByUserId(id)) {
            throw new BadRequestException("This account has a student profile. Delete it from Student Management.");
        }
        if (instructorRepository.existsByUserId(id)) {
            throw new BadRequestException("This account has an instructor profile. Delete it from Instructor Management.");
        }
        if (user.getRole().getName() == Role.RoleName.SYSTEM_ADMIN
                && userRepository.countByRole_Name(Role.RoleName.SYSTEM_ADMIN) <= 1) {
            throw new BadRequestException("At least one system administrator account must remain.");
        }
        if (announcementRepository.countByAuthorId(id) > 0) {
            throw new BadRequestException("This account authored announcements and cannot be deleted. "
                    + "Deactivate the account instead.");
        }

        notificationRepository.deleteByUserId(id);
        passwordResetTokenRepository.deleteByUserId(id);
        activityLogRepository.detachUser(id);
        userRepository.delete(user);
        activityLogService.recordCurrent("USER_DELETE", "User", id,
                "Deleted user account '" + user.getUsername() + "'");
    }

    @Transactional(readOnly = true)
    public User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    private Role.RoleName parseRole(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Role is required.");
        }
        try {
            return Role.RoleName.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid role.");
        }
    }

    private Role.RoleName parseRoleFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Role.RoleName.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid role.");
        }
    }

    private User.Status parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return User.Status.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid account status.");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
