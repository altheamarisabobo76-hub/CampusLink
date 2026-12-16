package com.campuslink.service;

import com.campuslink.dto.AuthDtos;
import com.campuslink.entity.Instructor;
import com.campuslink.entity.PasswordResetToken;
import com.campuslink.entity.RevokedToken;
import com.campuslink.entity.Role;
import com.campuslink.entity.Student;
import com.campuslink.entity.User;
import com.campuslink.exception.BadRequestException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.InstructorRepository;
import com.campuslink.repository.PasswordResetTokenRepository;
import com.campuslink.repository.RevokedTokenRepository;
import com.campuslink.repository.RoleRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.repository.UserRepository;
import com.campuslink.security.CurrentUserService;
import com.campuslink.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentRepository studentRepository;
    private final InstructorRepository instructorRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUserService currentUserService;
    private final SettingsService settingsService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;

    @Value("${app.password-reset.expose-token:true}")
    private boolean exposeResetToken;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       StudentRepository studentRepository,
                       InstructorRepository instructorRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       RevokedTokenRepository revokedTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       CurrentUserService currentUserService,
                       SettingsService settingsService,
                       ActivityLogService activityLogService,
                       EventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentRepository = studentRepository;
        this.instructorRepository = instructorRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUserService = currentUserService;
        this.settingsService = settingsService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        String identifier = request.username().trim();
        User user = userRepository.findByUsernameOrEmail(identifier, identifier.toLowerCase()).orElse(null);

        if (user == null) {
            activityLogService.record(null, "LOGIN_FAILED", "User", null,
                    "Failed login attempt for unknown account '" + identifier + "'");
            throw new BadCredentialsException("Invalid username/email or password.");
        }

        if (user.getStatus() == User.Status.INACTIVE) {
            activityLogService.record(user, "LOGIN_BLOCKED", "User", user.getId(),
                    "Login blocked because the account is inactive");
            throw new BadCredentialsException("This account is inactive. Please contact the administrator.");
        }

        if (user.getStatus() == User.Status.LOCKED) {
            if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
                activityLogService.record(user, "LOGIN_BLOCKED", "User", user.getId(),
                        "Login blocked because the account is temporarily locked");
                throw new BadCredentialsException("This account is temporarily locked. Try again after "
                        + user.getLockedUntil().toLocalTime().withNano(0) + ".");
            }
            user.setStatus(User.Status.ACTIVE);
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int maxAttempts = settingsService.getInt("security.max_login_attempts", 5);
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            String message = "Invalid username/email or password.";
            if (attempts >= maxAttempts) {
                int lockMinutes = settingsService.getInt("security.lockout_minutes", 15);
                user.setStatus(User.Status.LOCKED);
                user.setLockedUntil(LocalDateTime.now().plusMinutes(lockMinutes));
                userRepository.save(user);
                activityLogService.record(user, "LOGIN_LOCKED", "User", user.getId(),
                        "Account locked after " + attempts + " failed login attempts");
                throw new BadCredentialsException("Too many failed attempts. The account is locked for "
                        + lockMinutes + " minutes.");
            }
            userRepository.save(user);
            activityLogService.record(user, "LOGIN_FAILED", "User", user.getId(),
                    "Failed login attempt (" + attempts + "/" + maxAttempts + ")");
            throw new BadCredentialsException(message + " Attempt " + attempts + " of " + maxAttempts + ".");
        }

        if (request.role() != null && !request.role().isBlank()
                && !user.getRole().getName().name().equalsIgnoreCase(request.role().trim())) {
            activityLogService.record(user, "LOGIN_ROLE_MISMATCH", "User", user.getId(),
                    "Login denied because the selected role did not match the account role");
            throw new BadCredentialsException("The selected role does not match this account.");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        activityLogService.record(user, "LOGIN_SUCCESS", "User", user.getId(),
                "Signed in as " + user.getRole().getName().name());

        Map<String, Object> event = new LinkedHashMap<>();
        event.put("userId", user.getId());
        event.put("username", user.getUsername());
        event.put("role", user.getRole().getName().name());
        event.put("loginStatus", "SUCCESS");
        eventPublisher.publish("user.login", event);

        String token = jwtService.generateToken(user);
        return new AuthDtos.LoginResponse(token, "Bearer", jwtService.getExpirationMs() / 1000,
                buildSessionUser(user));
    }

    @Transactional
    public AuthDtos.LoginResponse register(AuthDtos.RegisterRequest request) {
        if (!settingsService.getBoolean("registration.enabled", true)) {
            throw new BadRequestException("Self-registration is currently disabled. Please contact the administrator.");
        }
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new BadRequestException("Username already exists.");
        }
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new BadRequestException("Email already exists.");
        }

        String roleInput = request.role() == null || request.role().isBlank() ? "STUDENT" : request.role().trim().toUpperCase();
        if (!"STUDENT".equals(roleInput) && !"INSTRUCTOR".equals(roleInput)) {
            throw new BadRequestException("Only student or instructor self-registration is allowed.");
        }
        Role.RoleName roleName = "INSTRUCTOR".equals(roleInput) ? Role.RoleName.INSTRUCTOR : Role.RoleName.STUDENT;
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new BadRequestException(roleName.name() + " role is not configured."));

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setStatus(User.Status.ACTIVE);
        userRepository.save(user);

        if (roleName == Role.RoleName.STUDENT) {
            if (request.studentNumber() == null || request.studentNumber().isBlank()) {
                throw new BadRequestException("Student number is required.");
            }
            if (request.program() == null || request.program().isBlank()) {
                throw new BadRequestException("Program is required.");
            }
            if (request.yearLevel() == null) {
                throw new BadRequestException("Year level is required.");
            }
            if (studentRepository.existsByStudentNumber(request.studentNumber().trim())) {
                throw new BadRequestException("Student number already exists.");
            }
            Student student = new Student();
            student.setStudentNumber(request.studentNumber().trim());
            student.setUser(user);
            student.setProgram(request.program().trim());
            student.setYearLevel(request.yearLevel());
            student.setSection(request.section() == null || request.section().isBlank() ? null : request.section().trim());
            student.setEnrollmentStatus(Student.EnrollmentStatus.ENROLLED);
            studentRepository.save(student);

            activityLogService.record(user, "STUDENT_REGISTER", "Student", student.getId(),
                    "Self-registered student account " + student.getStudentNumber());

            Map<String, Object> event = new LinkedHashMap<>();
            event.put("studentId", student.getId());
            event.put("userId", user.getId());
            event.put("studentNumber", student.getStudentNumber());
            event.put("username", user.getUsername());
            event.put("email", user.getEmail());
            event.put("role", "STUDENT");
            event.put("status", user.getStatus().name());
            eventPublisher.publish("student.registered", event);
        } else {
            if (request.employeeNumber() == null || request.employeeNumber().isBlank()) {
                throw new BadRequestException("Employee number is required.");
            }
            if (request.department() == null || request.department().isBlank()) {
                throw new BadRequestException("Department is required.");
            }
            if (instructorRepository.existsByEmployeeNumber(request.employeeNumber().trim())) {
                throw new BadRequestException("Employee number already exists.");
            }
            Instructor instructor = new Instructor();
            instructor.setEmployeeNumber(request.employeeNumber().trim());
            instructor.setUser(user);
            instructor.setDepartment(request.department().trim());
            instructor.setPosition(request.position() == null || request.position().isBlank() ? null : request.position().trim());
            instructor.setSpecialization(request.specialization() == null || request.specialization().isBlank() ? null : request.specialization().trim());
            instructor.setHireDate(request.hireDate());
            instructor.setOffice(request.office() == null || request.office().isBlank() ? null : request.office().trim());
            instructorRepository.save(instructor);

            activityLogService.record(user, "INSTRUCTOR_REGISTER", "Instructor", instructor.getId(),
                    "Self-registered instructor account " + instructor.getEmployeeNumber());
        }

        String token = jwtService.generateToken(user);
        return new AuthDtos.LoginResponse(token, "Bearer", jwtService.getExpirationMs() / 1000,
                buildSessionUser(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.SessionUser me() {
        return buildSessionUser(currentUserService.requireCurrentUser());
    }

    @Transactional
    public AuthDtos.ForgotPasswordResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String generic = "If the email is registered, a password reset link has been created.";
        User user = userRepository.findByEmail(request.email().trim().toLowerCase()).orElse(null);
        if (user == null) {
            return new AuthDtos.ForgotPasswordResponse(generic, null);
        }

        passwordResetTokenRepository.invalidateAllForUser(user.getId());
        String rawToken = generateResetToken();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(sha256(rawToken));
        token.setExpiresAt(LocalDateTime.now().plusMinutes(30));
        token.setUsed(false);
        passwordResetTokenRepository.save(token);

        activityLogService.record(user, "PASSWORD_RESET_REQUEST", "User", user.getId(),
                "Requested a password reset token");

        String message = "A password reset token has been generated. It expires in 30 minutes.";
        return new AuthDtos.ForgotPasswordResponse(message, exposeResetToken ? rawToken : null);
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(sha256(request.token().trim()))
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token."));
        if (token.isUsed() || token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Invalid or expired password reset token.");
        }
        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        if (user.getStatus() == User.Status.LOCKED) {
            user.setStatus(User.Status.ACTIVE);
        }
        userRepository.save(user);
        token.setUsed(true);
        passwordResetTokenRepository.save(token);

        activityLogService.record(user, "PASSWORD_RESET", "User", user.getId(),
                "Password was reset using a reset token");
    }

    @Transactional
    public void changePassword(AuthDtos.ChangePasswordRequest request) {
        User user = currentUserService.requireCurrentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("The current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("The new password must be different from the current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        activityLogService.record(user, "PASSWORD_CHANGE", "User", user.getId(),
                "Changed account password");
    }

    @Transactional
    public AuthDtos.SessionUser updateProfile(AuthDtos.ProfileUpdateRequest request) {
        User user = currentUserService.requireCurrentUser();
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }
        if (request.email() != null && !request.email().isBlank()
                && !request.email().equalsIgnoreCase(user.getEmail())) {
            userRepository.findByEmail(request.email().trim().toLowerCase()).ifPresent(existing -> {
                throw new BadRequestException("Email already exists.");
            });
            user.setEmail(request.email().trim().toLowerCase());
        }
        user.setPhone(request.phone());
        if (request.profilePhoto() != null) {
            String photo = request.profilePhoto().trim();
            if (photo.isEmpty()) {
                user.setProfilePhoto(null);
            } else {
                if (!photo.matches("^data:image/(png|jpe?g|webp);base64,[A-Za-z0-9+/=]+$")) {
                    throw new BadRequestException("Profile photo must be a PNG, JPEG or WebP image.");
                }
                user.setProfilePhoto(photo);
            }
        }
        userRepository.save(user);

        studentRepository.findByUserId(user.getId()).ifPresent(student -> {
            if (request.address() != null) {
                student.setAddress(request.address().isBlank() ? null : request.address().trim());
            }
            if (request.guardianName() != null) {
                student.setGuardianName(request.guardianName().isBlank() ? null : request.guardianName().trim());
            }
            if (request.guardianPhone() != null) {
                student.setGuardianPhone(request.guardianPhone().isBlank() ? null : request.guardianPhone().trim());
            }
            studentRepository.save(student);
        });

        instructorRepository.findByUserId(user.getId()).ifPresent(instructor -> {
            if (request.specialization() != null) {
                instructor.setSpecialization(request.specialization().isBlank()
                        ? null : request.specialization().trim());
            }
            if (request.office() != null) {
                instructor.setOffice(request.office().isBlank() ? null : request.office().trim());
            }
            instructorRepository.save(instructor);
        });

        activityLogService.record(user, "PROFILE_UPDATE", "User", user.getId(),
                "Updated personal profile information");
        return buildSessionUser(user);
    }

    @Transactional
    public void logout(String authorizationHeader) {
        User user = currentUserService.requireCurrentUser();
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7).trim();
            try {
                String jti = jwtService.extractJti(token);
                LocalDateTime expiresAt = jwtService.extractExpiration(token);
                if (jti != null && !revokedTokenRepository.existsByJti(jti)) {
                    RevokedToken revokedToken = new RevokedToken();
                    revokedToken.setJti(jti);
                    revokedToken.setExpiresAt(expiresAt);
                    revokedToken.setRevokedAt(LocalDateTime.now());
                    revokedTokenRepository.save(revokedToken);
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                // The token was already invalid; logout still succeeds.
            }
        }
        activityLogService.record(user, "LOGOUT", "User", user.getId(), "Signed out of CampusLink");
    }

    @Transactional(readOnly = true)
    public AuthDtos.SessionUser buildSessionUser(User user) {
        Long studentId = null;
        Long instructorId = null;
        String studentNumber = null;
        String employeeNumber = null;
        String program = null;
        String section = null;

        Student student = studentRepository.findByUserId(user.getId()).orElse(null);
        if (student != null) {
            studentId = student.getId();
            studentNumber = student.getStudentNumber();
            program = student.getProgram();
            section = student.getSection();
        }
        Instructor instructor = instructorRepository.findByUserId(user.getId()).orElse(null);
        if (instructor != null) {
            instructorId = instructor.getId();
            employeeNumber = instructor.getEmployeeNumber();
        }
        return AuthDtos.SessionUser.from(user, studentId, instructorId,
                studentNumber, employeeNumber, program, section);
    }

    private String generateResetToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash reset token", ex);
        }
    }
}
