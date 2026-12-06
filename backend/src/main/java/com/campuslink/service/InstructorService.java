package com.campuslink.service;

import com.campuslink.dto.InstructorDtos;
import com.campuslink.entity.Instructor;
import com.campuslink.entity.Role;
import com.campuslink.entity.User;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.repository.ActivityLogRepository;
import com.campuslink.repository.AnnouncementRepository;
import com.campuslink.repository.GradeRepository;
import com.campuslink.repository.InstructorRepository;
import com.campuslink.repository.NotificationRepository;
import com.campuslink.repository.PasswordResetTokenRepository;
import com.campuslink.repository.RoleRepository;
import com.campuslink.repository.ScheduleRepository;
import com.campuslink.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InstructorService {

    private final InstructorRepository instructorRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ScheduleRepository scheduleRepository;
    private final AnnouncementRepository announcementRepository;
    private final GradeRepository gradeRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public InstructorService(InstructorRepository instructorRepository,
                             UserRepository userRepository,
                             RoleRepository roleRepository,
                             ScheduleRepository scheduleRepository,
                             AnnouncementRepository announcementRepository,
                             GradeRepository gradeRepository,
                             NotificationRepository notificationRepository,
                             PasswordResetTokenRepository passwordResetTokenRepository,
                             ActivityLogRepository activityLogRepository,
                             PasswordEncoder passwordEncoder,
                             ActivityLogService activityLogService) {
        this.instructorRepository = instructorRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.scheduleRepository = scheduleRepository;
        this.announcementRepository = announcementRepository;
        this.gradeRepository = gradeRepository;
        this.notificationRepository = notificationRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<InstructorDtos.InstructorResponse> list(String q, String department) {
        return instructorRepository.search(blankToNull(q), blankToNull(department))
                .stream().map(InstructorDtos.InstructorResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InstructorDtos.InstructorOption> options() {
        return instructorRepository.findAllDetailed()
                .stream().map(InstructorDtos.InstructorOption::from).toList();
    }

    @Transactional(readOnly = true)
    public InstructorDtos.InstructorResponse get(Long id) {
        return InstructorDtos.InstructorResponse.from(findInstructor(id));
    }

    @Transactional
    public InstructorDtos.InstructorResponse create(InstructorDtos.InstructorRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new BadRequestException("A password is required when creating an instructor account.");
        }
        if (instructorRepository.existsByEmployeeNumber(request.employeeNumber().trim())) {
            throw new BadRequestException("Employee number already exists.");
        }
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new BadRequestException("Username already exists.");
        }
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new BadRequestException("Email already exists.");
        }

        Role role = roleRepository.findByName(Role.RoleName.INSTRUCTOR)
                .orElseThrow(() -> new BadRequestException("INSTRUCTOR role is not configured."));

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setStatus(parseUserStatus(request.status(), User.Status.ACTIVE));
        userRepository.save(user);

        Instructor instructor = new Instructor();
        instructor.setEmployeeNumber(request.employeeNumber().trim());
        instructor.setUser(user);
        applyFields(instructor, request);
        instructorRepository.save(instructor);

        activityLogService.recordCurrent("INSTRUCTOR_CREATE", "Instructor", instructor.getId(),
                "Created instructor " + instructor.getEmployeeNumber() + " (" + user.getFullName() + ")");
        return InstructorDtos.InstructorResponse.from(instructor);
    }

    @Transactional
    public InstructorDtos.InstructorResponse update(Long id, InstructorDtos.InstructorRequest request) {
        Instructor instructor = findInstructor(id);
        User user = instructor.getUser();

        if (!instructor.getEmployeeNumber().equalsIgnoreCase(request.employeeNumber().trim())
                && instructorRepository.existsByEmployeeNumber(request.employeeNumber().trim())) {
            throw new BadRequestException("Employee number already exists.");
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
        if (request.status() != null && !request.status().isBlank()) {
            user.setStatus(parseUserStatus(request.status(), user.getStatus()));
        }
        if (request.password() != null && !request.password().isBlank()) {
            if (request.password().length() < 8) {
                throw new BadRequestException("Password must be at least 8 characters.");
            }
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        userRepository.save(user);

        instructor.setEmployeeNumber(request.employeeNumber().trim());
        applyFields(instructor, request);
        instructorRepository.save(instructor);

        activityLogService.recordCurrent("INSTRUCTOR_UPDATE", "Instructor", instructor.getId(),
                "Updated instructor " + instructor.getEmployeeNumber() + " (" + user.getFullName() + ")");
        return InstructorDtos.InstructorResponse.from(instructor);
    }

    @Transactional
    public void delete(Long id) {
        Instructor instructor = findInstructor(id);
        if (scheduleRepository.countByInstructorId(id) > 0) {
            throw new BadRequestException("Cannot delete an instructor who still has assigned class schedules. "
                    + "Reassign or remove the schedules first.");
        }
        if (announcementRepository.countByAuthorId(instructor.getUser().getId()) > 0) {
            throw new BadRequestException("Cannot delete an instructor who authored announcements. "
                    + "Archive or remove those announcements first.");
        }

        Long userId = instructor.getUser().getId();
        String employeeNumber = instructor.getEmployeeNumber();
        gradeRepository.detachSubmittedBy(userId);
        notificationRepository.deleteByUserId(userId);
        passwordResetTokenRepository.deleteByUserId(userId);
        activityLogRepository.detachUser(userId);
        instructorRepository.delete(instructor);
        instructorRepository.flush();
        userRepository.deleteById(userId);

        activityLogService.recordCurrent("INSTRUCTOR_DELETE", "Instructor", id,
                "Deleted instructor " + employeeNumber);
    }

    @Transactional(readOnly = true)
    public Instructor findInstructor(Long id) {
        return instructorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found."));
    }

    private void applyFields(Instructor instructor, InstructorDtos.InstructorRequest request) {
        instructor.setDepartment(request.department().trim());
        instructor.setPosition(blankToNull(request.position()));
        instructor.setSpecialization(blankToNull(request.specialization()));
        instructor.setHireDate(request.hireDate());
        instructor.setOffice(blankToNull(request.office()));
    }

    private User.Status parseUserStatus(String value, User.Status fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return User.Status.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid account status.");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
