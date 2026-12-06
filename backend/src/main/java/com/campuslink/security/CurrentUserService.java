package com.campuslink.security;

import com.campuslink.entity.Instructor;
import com.campuslink.entity.Role;
import com.campuslink.entity.Student;
import com.campuslink.entity.User;
import com.campuslink.repository.InstructorRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final InstructorRepository instructorRepository;

    public CurrentUserService(UserRepository userRepository,
                              StudentRepository studentRepository,
                              InstructorRepository instructorRepository) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.instructorRepository = instructorRepository;
    }

    public User requireCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new AccessDeniedException("Authentication is required.");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user no longer exists."));
    }

    public Long getUserId() {
        return requireCurrentUser().getId();
    }

    public String getRole() {
        return requireCurrentUser().getRole().getName().name();
    }

    public boolean hasRole(Role.RoleName roleName) {
        return requireCurrentUser().getRole().getName() == roleName;
    }

    public boolean isStudent() {
        return hasRole(Role.RoleName.STUDENT);
    }

    public boolean isInstructor() {
        return hasRole(Role.RoleName.INSTRUCTOR);
    }

    public boolean isAdministrator() {
        return hasRole(Role.RoleName.ADMIN);
    }

    public boolean isSystemAdministrator() {
        return hasRole(Role.RoleName.SYSTEM_ADMIN);
    }

    public boolean isAcademicAdmin() {
        return isAdministrator() || isSystemAdministrator();
    }

    public Student requireCurrentStudent() {
        return studentRepository.findByUserId(getUserId())
                .orElseThrow(() -> new AccessDeniedException("No student profile is linked to this account."));
    }

    public Instructor requireCurrentInstructor() {
        return instructorRepository.findByUserId(getUserId())
                .orElseThrow(() -> new AccessDeniedException("No instructor profile is linked to this account."));
    }
}
