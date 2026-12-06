package com.campuslink.service;

import com.campuslink.dto.StudentDtos;
import com.campuslink.entity.Attendance;
import com.campuslink.entity.Enrollment;
import com.campuslink.entity.Grade;
import com.campuslink.entity.Role;
import com.campuslink.entity.Student;
import com.campuslink.entity.User;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.ActivityLogRepository;
import com.campuslink.repository.AttendanceRepository;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.GradeRepository;
import com.campuslink.repository.NotificationRepository;
import com.campuslink.repository.PasswordResetTokenRepository;
import com.campuslink.repository.RoleRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.repository.UserRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final GradeRepository gradeRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;

    public StudentService(StudentRepository studentRepository,
                          UserRepository userRepository,
                          RoleRepository roleRepository,
                          EnrollmentRepository enrollmentRepository,
                          AttendanceRepository attendanceRepository,
                          GradeRepository gradeRepository,
                          NotificationRepository notificationRepository,
                          PasswordResetTokenRepository passwordResetTokenRepository,
                          ActivityLogRepository activityLogRepository,
                          PasswordEncoder passwordEncoder,
                          CurrentUserService currentUserService,
                          ActivityLogService activityLogService,
                          EventPublisher eventPublisher) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.gradeRepository = gradeRepository;
        this.notificationRepository = notificationRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<StudentDtos.StudentResponse> list(String q, String program, Integer yearLevel) {
        return studentRepository.search(blankToNull(q), blankToNull(program), yearLevel)
                .stream().map(StudentDtos.StudentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<StudentDtos.StudentOption> options() {
        return studentRepository.findAllDetailed()
                .stream().map(StudentDtos.StudentOption::from).toList();
    }

    @Transactional(readOnly = true)
    public StudentDtos.StudentResponse get(Long id) {
        Student student = findStudent(id);
        if (!currentUserService.isAcademicAdmin()) {
            Long currentStudentId = currentUserService.requireCurrentStudent().getId();
            if (!currentStudentId.equals(student.getId())) {
                throw new AccessDeniedException("Students can only access their own record.");
            }
        }
        return StudentDtos.StudentResponse.from(student);
    }

    @Transactional(readOnly = true)
    public StudentDtos.StudentResponse me() {
        return StudentDtos.StudentResponse.from(currentUserService.requireCurrentStudent());
    }

    @Transactional
    public StudentDtos.StudentResponse create(StudentDtos.StudentRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new BadRequestException("A password is required when creating a student account.");
        }
        if (studentRepository.existsByStudentNumber(request.studentNumber().trim())) {
            throw new BadRequestException("Student number already exists.");
        }
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new BadRequestException("Username already exists.");
        }
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new BadRequestException("Email already exists.");
        }

        Role role = roleRepository.findByName(Role.RoleName.STUDENT)
                .orElseThrow(() -> new BadRequestException("STUDENT role is not configured."));

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setStatus(parseUserStatus(request.status(), User.Status.ACTIVE));
        userRepository.save(user);

        Student student = new Student();
        student.setStudentNumber(request.studentNumber().trim());
        student.setUser(user);
        applyStudentFields(student, request);
        studentRepository.save(student);

        activityLogService.recordCurrent("STUDENT_CREATE", "Student", student.getId(),
                "Created student " + student.getStudentNumber() + " (" + user.getFullName() + ")");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("studentId", student.getId());
        data.put("userId", user.getId());
        data.put("studentNumber", student.getStudentNumber());
        data.put("username", user.getUsername());
        data.put("email", user.getEmail());
        data.put("role", role.getName().name());
        data.put("status", user.getStatus().name());
        eventPublisher.publish("student.registered", data);

        return StudentDtos.StudentResponse.from(student);
    }

    @Transactional
    public StudentDtos.StudentResponse update(Long id, StudentDtos.StudentRequest request) {
        Student student = findStudent(id);
        User user = student.getUser();

        if (!student.getStudentNumber().equalsIgnoreCase(request.studentNumber().trim())
                && studentRepository.existsByStudentNumber(request.studentNumber().trim())) {
            throw new BadRequestException("Student number already exists.");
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

        student.setStudentNumber(request.studentNumber().trim());
        applyStudentFields(student, request);
        studentRepository.save(student);

        activityLogService.recordCurrent("STUDENT_UPDATE", "Student", student.getId(),
                "Updated student " + student.getStudentNumber() + " (" + user.getFullName() + ")");
        return StudentDtos.StudentResponse.from(student);
    }

    @Transactional
    public void delete(Long id) {
        Student student = findStudent(id);
        Long userId = student.getUser().getId();
        String studentNumber = student.getStudentNumber();

        attendanceRepository.deleteByStudentId(id);
        gradeRepository.deleteByStudentId(id);
        enrollmentRepository.deleteByStudentId(id);
        notificationRepository.deleteByUserId(userId);
        passwordResetTokenRepository.deleteByUserId(userId);
        activityLogRepository.detachUser(userId);

        studentRepository.delete(student);
        studentRepository.flush();
        userRepository.deleteById(userId);

        activityLogService.recordCurrent("STUDENT_DELETE", "Student", id,
                "Deleted student " + studentNumber + " and related academic records");
    }

    @Transactional(readOnly = true)
    public Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
    }

    private void applyStudentFields(Student student, StudentDtos.StudentRequest request) {
        student.setProgram(request.program().trim());
        student.setYearLevel(request.yearLevel());
        student.setSection(blankToNull(request.section()));
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(blankToNull(request.gender()));
        student.setAddress(blankToNull(request.address()));
        student.setGuardianName(blankToNull(request.guardianName()));
        student.setGuardianPhone(blankToNull(request.guardianPhone()));
        try {
            student.setEnrollmentStatus(request.enrollmentStatus() == null || request.enrollmentStatus().isBlank()
                    ? Student.EnrollmentStatus.ENROLLED
                    : Student.EnrollmentStatus.valueOf(request.enrollmentStatus().toUpperCase()));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid enrollment status.");
        }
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

    @Transactional(readOnly = true)
    public long countEnrolled() {
        return studentRepository.countByEnrollmentStatus(Student.EnrollmentStatus.ENROLLED);
    }
}
