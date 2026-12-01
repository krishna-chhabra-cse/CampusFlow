package com.campus.controller;

import com.campus.model.Role;
import com.campus.model.User;
import com.campus.repository.UserRepository;
import com.campus.repository.UserSettingsRepository;
import com.campus.security.SecurityUser;
import com.campus.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller for User Profile, Account Security, and Preference Governance.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserController(UserRepository userRepository,
                          UserSettingsRepository userSettingsRepository,
                          PasswordEncoder passwordEncoder,
                          AuditService auditService) {
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /**
     * Retrieves currently authenticated user profile and combined settings.
     */
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal SecurityUser authUser) {
        Long userId = authUser.getUser().getId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        Map<String, Object> settings = userSettingsRepository.findByUserId(userId);

        Map<String, Object> response = new HashMap<>(settings);
        response.put("id", user.getId());
        response.put("username", user.getUsername());
        response.put("fullName", user.getFullName());
        response.put("email", user.getEmail());
        response.put("studentId", user.getStudentId() != null ? user.getStudentId() : "");
        response.put("department", user.getDepartment());
        response.put("yearOfStudy", user.getYearOfStudy() != null ? user.getYearOfStudy() : "");
        response.put("role", user.getRole().name());
        response.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : "");

        return ResponseEntity.ok(response);
    }

    /**
     * Updates editable personal profile information (Full Name, Department, Phone).
     * Institutional Email, Account ID, and Role CANNOT be modified.
     */
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestBody Map<String, String> payload,
                                          @AuthenticationPrincipal SecurityUser authUser) {
        Long userId = authUser.getUser().getId();
        String fullName = payload.get("fullName");
        String department = payload.get("department");
        String phone = payload.get("phone");

        if (fullName == null || fullName.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Full Name is required."));
        }
        if (department == null || department.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Department is required."));
        }

        userRepository.updateProfile(userId, fullName.trim(), department.trim());

        // Update phone in settings
        Map<String, Object> settings = userSettingsRepository.findByUserId(userId);
        settings.put("phone", phone != null ? phone.trim() : "");
        userSettingsRepository.saveOrUpdate(userId, settings);

        auditService.recordAudit("USER_PROFILE_UPDATE", "USER", String.valueOf(userId),
                userId, authUser.getUsername(), "Updated profile details (Name: " + fullName + ", Dept: " + department + ")");

        log.info("User {} updated profile information", authUser.getUsername());
        return ResponseEntity.ok(Map.of("message", "Profile updated successfully.", "fullName", fullName, "department", department));
    }

    /**
     * Changes password with current password verification and length validation.
     */
    @PutMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> payload,
                                            @AuthenticationPrincipal SecurityUser authUser) {
        Long userId = authUser.getUser().getId();
        String currentPassword = payload.get("currentPassword");
        String newPassword = payload.get("newPassword");

        if (currentPassword == null || currentPassword.isBlank() || newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Current password and new password are required."));
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Current password does not match our records."));
        }

        if (newPassword.length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("error", "New password must be at least 6 characters long."));
        }

        String hashed = passwordEncoder.encode(newPassword);
        userRepository.updatePassword(userId, hashed);

        auditService.recordAudit("PASSWORD_CHANGE", "USER", String.valueOf(userId),
                userId, authUser.getUsername(), "User updated their account password");

        log.info("User {} successfully changed their password", authUser.getUsername());
        return ResponseEntity.ok(Map.of("message", "Password changed successfully."));
    }

    /**
     * Updates Privacy, Notification, and Appearance preferences.
     */
    @PutMapping("/settings")
    public ResponseEntity<?> updateSettings(@RequestBody Map<String, Object> settings,
                                            @AuthenticationPrincipal SecurityUser authUser) {
        Long userId = authUser.getUser().getId();

        // If user is not ADMIN, ignore/strip admin settings to prevent privilege alteration
        if (authUser.getUser().getRole() != Role.ADMIN) {
            settings.remove("admin_auto_escalation_hours");
            settings.remove("admin_require_approval_all");
        }

        userSettingsRepository.saveOrUpdate(userId, settings);

        auditService.recordAudit("USER_SETTINGS_UPDATE", "USER_SETTINGS", String.valueOf(userId),
                userId, authUser.getUsername(), "Updated privacy, notification, and appearance settings");

        log.info("User {} updated their preferences", authUser.getUsername());
        return ResponseEntity.ok(Map.of("message", "Preferences saved successfully."));
    }

    /**
     * Gets user settings.
     */
    @GetMapping("/settings")
    public ResponseEntity<?> getSettings(@AuthenticationPrincipal SecurityUser authUser) {
        Long userId = authUser.getUser().getId();
        return ResponseEntity.ok(userSettingsRepository.findByUserId(userId));
    }
}
