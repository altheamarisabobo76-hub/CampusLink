package com.campuslink.config;

import com.campuslink.entity.Role;
import com.campuslink.entity.SystemSetting;
import com.campuslink.entity.User;
import com.campuslink.repository.RoleRepository;
import com.campuslink.repository.SystemSettingRepository;
import com.campuslink.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Order(10) // Run after DemoDataSeeder (Order 2) so demo-password fixes apply even on fresh seeded DBs
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.demo-accounts.fix-passwords:true}")
    private boolean fixDemoAccountPasswords;

    public DataInitializer(RoleRepository roleRepository, SystemSettingRepository settingRepository,
                           UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.settingRepository = settingRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }

        seedRole(Role.RoleName.STUDENT, "Student", "Views personal schedule, attendance, grades, and announcements");
        seedRole(Role.RoleName.INSTRUCTOR, "Instructor", "Manages assigned classes, attendance, grades, and announcements");
        seedRole(Role.RoleName.ADMIN, "Administrator", "Manages students, instructors, subjects, classrooms, and schedules");
        seedRole(Role.RoleName.SYSTEM_ADMIN, "System Administrator", "Manages users, system settings, activity logs, and integrations");

        Map<String, String[]> settings = new LinkedHashMap<>();
        settings.put("institution.name", new String[]{"CampusLink University", "Institution", "Official institution name"});
        settings.put("academic.current_year", new String[]{"2026-2027", "Academic", "Current academic year"});
        settings.put("academic.current_semester", new String[]{"First Semester", "Academic", "Current semester"});
        settings.put("registration.enabled", new String[]{"true", "Registration", "Allow student self-registration"});
        settings.put("security.max_login_attempts", new String[]{"5", "Security", "Failed logins before an account is locked"});
        settings.put("security.lockout_minutes", new String[]{"15", "Security", "Account lockout duration in minutes"});
        settings.put("attendance.late_threshold_minutes", new String[]{"15", "Attendance", "Minutes after class start before a mark is considered late"});
        settings.put("grading.passing_grade", new String[]{"3.00", "Grading", "Highest final rating that still counts as passed"});
        settings.put("system.maintenance_mode", new String[]{"false", "System", "Show the maintenance notice on the login page"});
        settings.put("report.default_semester", new String[]{"First Semester", "Reports", "Default semester filter for reports"});
        settings.put("institution.address", new String[]{"123 University Avenue, Campus City", "Institution", "Institution mailing address"});
        settings.put("institution.email", new String[]{"registrar@campuslink.edu", "Institution", "Registrar contact email"});

        settings.forEach((key, value) -> seedSetting(key, value[0], value[2], value[1]));

        fixDemoAccountPasswords();

        log.info("CampusLink reference data is ready (roles and system settings).");
    }

    private void seedRole(Role.RoleName name, String displayName, String description) {
        if (roleRepository.findByName(name).isEmpty()) {
            Role role = new Role();
            role.setName(name);
            role.setDescription(displayName + " - " + description);
            roleRepository.save(role);
        }
    }

    private void seedSetting(String key, String value, String description, String category) {
        if (settingRepository.findBySettingKey(key).isEmpty()) {
            SystemSetting setting = new SystemSetting();
            setting.setSettingKey(key);
            setting.setSettingValue(value);
            setting.setDescription(description);
            setting.setCategory(category);
            settingRepository.save(setting);
        }
    }

    /**
     * Ensures the known demo accounts can log in with their documented passwords.
     * This is safe for hosted demos (Render) where the DB may have drifted; it only
     * touches the specific demo usernames.
     */
    private void fixDemoAccountPasswords() {
        if (!fixDemoAccountPasswords) {
            return;
        }
        Map<String, String> demoPasswords = new LinkedHashMap<>();
        // Students
        demoPasswords.put("student01", "Student@123");
        demoPasswords.put("student02", "Student@123");
        demoPasswords.put("student03", "Student@123");
        demoPasswords.put("student04", "Student@123");
        demoPasswords.put("student05", "Student@123");
        demoPasswords.put("student06", "Student@123");
        demoPasswords.put("student07", "Student@123");
        demoPasswords.put("student08", "Student@123");
        // Instructors
        demoPasswords.put("instructor01", "Instructor@123");
        demoPasswords.put("instructor02", "Instructor@123");
        demoPasswords.put("instructor03", "Instructor@123");
        demoPasswords.put("instructor04", "Instructor@123");
        // Admins (keep demo usable)
        demoPasswords.put("admin01", "Admin@123");
        demoPasswords.put("admin02", "Admin@123");
        demoPasswords.put("sysadmin01", "SysAdmin@123");

        int fixed = 0;
        for (Map.Entry<String, String> entry : demoPasswords.entrySet()) {
            User user = userRepository.findByUsername(entry.getKey()).orElse(null);
            if (user == null) {
                continue;
            }
            boolean changed = false;
            // Reset when the stored hash does not match the documented password.
            if (user.getPasswordHash() == null || !passwordEncoder.matches(entry.getValue(), user.getPasswordHash())) {
                user.setPasswordHash(passwordEncoder.encode(entry.getValue()));
                changed = true;
            }
            // Also clear lockout/failed attempts so demo accounts are always usable.
            if (user.getFailedLoginAttempts() != 0 || user.getLockedUntil() != null || user.getStatus() != User.Status.ACTIVE) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(null);
                user.setStatus(User.Status.ACTIVE);
                changed = true;
            }
            if (changed) {
                userRepository.save(user);
                fixed++;
                log.info("Reset demo account password/state for username={}", entry.getKey());
            }
        }
        if (fixed > 0) {
            log.info("Fixed {} demo account(s).", fixed);
        }
    }
}
