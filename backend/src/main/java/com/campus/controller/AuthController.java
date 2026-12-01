package com.campus.controller;

import com.campus.model.PasswordResetToken;
import com.campus.model.Role;
import com.campus.model.User;
import com.campus.repository.PasswordResetTokenRepository;
import com.campus.repository.UserRepository;
import com.campus.security.JwtUtil;
import com.campus.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final Map<String, AuthResponse> googleAuthSessions = new ConcurrentHashMap<>();

    public AuthController(AuthenticationManager authenticationManager,
                          UserRepository userRepository,
                          PasswordResetTokenRepository passwordResetTokenRepository,
                          JwtUtil jwtUtil,
                          PasswordEncoder passwordEncoder,
                          AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    // ==========================================
    // Request/Response Records
    // ==========================================

    public record LoginRequest(String username, String password) {}

    public record AuthResponse(
            String token,
            Long userId,
            String username,
            String fullName,
            String email,
            String department,
            Role role
    ) {}

    public record SignupRequest(String fullName, String studentId, String email,
                                String department, String yearOfStudy, String password,
                                String role) {}

    public record ForgotPasswordRequest(String email) {}

    public record ResetPasswordRequest(String email, String otp, String newPassword) {}

    public record GoogleVerifyRequest(String sessionId, String email, String fullName, String credential) {}

    // ==========================================
    // LOGIN
    // ==========================================

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        log.info("Received login attempt for user: {}", request.username());
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password())
            );

            User user = userRepository.findByUsername(request.username())
                    .orElseThrow(() -> new IllegalArgumentException("User details not found"));

            String token = jwtUtil.generateToken(user);
            log.info("Login successful for user: {} (Role: {})", user.getUsername(), user.getRole());

            auditService.recordAudit("USER_LOGIN", "USER", String.valueOf(user.getId()),
                    user.getId(), user.getUsername(), "Successful authentication via REST API");

            return ResponseEntity.ok(new AuthResponse(
                    token,
                    user.getId(),
                    user.getUsername(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getDepartment(),
                    user.getRole()
            ));
        } catch (Exception ex) {
            log.warn("Login failed for user {}: {}", request.username(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "INVALID_CREDENTIALS", "message", "Invalid username or password"));
        }
    }

    // ==========================================
    // SIGNUP
    // ==========================================

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody SignupRequest request) {
        log.info("Received signup request for email: {} with role: {}", request.email(), request.role());

        // Validate required fields
        if (request.fullName() == null || request.fullName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "VALIDATION_ERROR", "message", "Full name is required"));
        }
        if (request.email() == null || request.email().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "VALIDATION_ERROR", "message", "Institutional email is required"));
        }
        if (request.department() == null || request.department().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "VALIDATION_ERROR", "message", "Department is required"));
        }
        if (request.password() == null || request.password().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "VALIDATION_ERROR", "message", "Password is required"));
        }

        // Validate email domain
        if (!request.email().toLowerCase().endsWith("@thapar.edu")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "INVALID_EMAIL", "message", "Only @thapar.edu institutional email addresses are allowed"));
        }

        // Validate password length
        if (request.password().length() < 6) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "WEAK_PASSWORD", "message", "Password must be at least 6 characters"));
        }

        // Determine & Validate Role
        Role assignedRole = Role.STUDENT;
        if (request.role() != null && !request.role().isBlank()) {
            String roleUpper = request.role().trim().toUpperCase();
            if (roleUpper.equals("ADMIN")) {
                log.warn("Blocked attempt to register an ADMIN account publicly: {}", request.email());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "FORBIDDEN", "message", "Administrative accounts cannot be created via public signup."));
            } else if (roleUpper.equals("FACULTY")) {
                assignedRole = Role.FACULTY;
            } else if (roleUpper.equals("STUDENT")) {
                assignedRole = Role.STUDENT;
            } else {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "INVALID_ROLE", "message", "Only Student and Faculty roles are permitted for registration."));
            }
        }

        // If Student, require Student ID and validate uniqueness
        String studentId = request.studentId() != null ? request.studentId().trim() : null;
        if (assignedRole == Role.STUDENT) {
            if (studentId == null || studentId.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "VALIDATION_ERROR", "message", "Student ID is required for student registration"));
            }
            if (userRepository.existsByStudentId(studentId)) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("error", "DUPLICATE_STUDENT_ID", "message", "An account with this Student ID already exists"));
            }
        } else {
            // For Faculty, studentId can be null or optional faculty ID
            if (studentId != null && studentId.isBlank()) {
                studentId = null;
            }
        }

        // Check duplicate email
        if (userRepository.existsByEmail(request.email())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "DUPLICATE_EMAIL", "message", "An account with this email already exists"));
        }

        try {
            // Create user
            User user = new User();
            String username = request.email().split("@")[0]; // Use email prefix as username
            // Ensure unique username if multiple prefix collisions
            int counter = 1;
            String uniqueUsername = username;
            while (userRepository.findByUsername(uniqueUsername).isPresent()) {
                uniqueUsername = username + counter++;
            }
            user.setUsername(uniqueUsername);
            user.setPassword(passwordEncoder.encode(request.password()));
            user.setFullName(request.fullName().trim());
            user.setEmail(request.email().trim().toLowerCase());
            user.setStudentId(studentId);
            user.setDepartment(request.department().trim());
            user.setYearOfStudy(assignedRole == Role.STUDENT ? request.yearOfStudy() : "Faculty Member");
            user.setRole(assignedRole);

            User saved = userRepository.save(user);
            log.info("New {} account created: {} (ID: {}, Username: {})", assignedRole, saved.getEmail(), saved.getId(), saved.getUsername());

            auditService.recordAudit("USER_SIGNUP", "USER", String.valueOf(saved.getId()),
                    saved.getId(), saved.getUsername(), "New " + assignedRole + " account registered via self-service signup");

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "message", "Account created successfully",
                            "userId", saved.getId(),
                            "username", saved.getUsername(),
                            "role", saved.getRole().name()
                    ));
        } catch (Exception ex) {
            log.error("Signup failed for {}: {}", request.email(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "SIGNUP_FAILED", "message", "Account creation failed: " + ex.getMessage()));
        }
    }

    // ==========================================
    // FORGOT PASSWORD
    // ==========================================

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        log.info("Password reset requested for email: {}", request.email());

        if (request.email() == null || request.email().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "VALIDATION_ERROR", "message", "Email is required"));
        }

        // Check if user exists
        if (!userRepository.existsByEmail(request.email())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "USER_NOT_FOUND", "message", "No account found with this email address"));
        }

        // Generate 6-digit OTP
        SecureRandom random = new SecureRandom();
        String otp = String.format("%06d", random.nextInt(1000000));

        // Save OTP with 10-minute expiry
        PasswordResetToken token = new PasswordResetToken(
                request.email(), otp, LocalDateTime.now().plusMinutes(10)
        );
        passwordResetTokenRepository.save(token);

        // Log OTP to console (since SMTP is not configured)
        log.info("╔══════════════════════════════════════════════════╗");
        log.info("║  PASSWORD RESET OTP for {}                       ", request.email());
        log.info("║  OTP: {}                                         ", otp);
        log.info("║  Expires in 10 minutes                           ");
        log.info("╚══════════════════════════════════════════════════╝");

        return ResponseEntity.ok(Map.of(
                "message", "Password reset OTP has been generated. Check the server console for the OTP code.",
                "note", "In production, the OTP would be sent via email. Currently logged to server console."
        ));
    }

    // ==========================================
    // RESET PASSWORD
    // ==========================================

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordRequest request) {
        log.info("Password reset attempt for email: {}", request.email());

        if (request.email() == null || request.email().isBlank() ||
            request.otp() == null || request.otp().isBlank() ||
            request.newPassword() == null || request.newPassword().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "VALIDATION_ERROR", "message", "Email, OTP, and new password are all required"));
        }

        if (request.newPassword().length() < 6) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "WEAK_PASSWORD", "message", "New password must be at least 6 characters"));
        }

        // Find latest valid token for this email
        var tokenOpt = passwordResetTokenRepository.findLatestValidByEmail(request.email());
        if (tokenOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "INVALID_OTP", "message", "No valid OTP found. It may have expired. Please request a new one."));
        }

        PasswordResetToken token = tokenOpt.get();

        // Verify OTP
        if (!token.getOtp().equals(request.otp())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "INVALID_OTP", "message", "Incorrect OTP. Please check and try again."));
        }

        // Check expiry
        if (token.isExpired()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "OTP_EXPIRED", "message", "OTP has expired. Please request a new one."));
        }

        // Find user and update password
        var userOpt = userRepository.findByEmail(request.email());
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "USER_NOT_FOUND", "message", "User account not found"));
        }

        User user = userOpt.get();
        String hashedPassword = passwordEncoder.encode(request.newPassword());
        userRepository.updatePassword(user.getId(), hashedPassword);

        // Mark token as used
        passwordResetTokenRepository.markUsed(token.getId());

        log.info("Password reset successful for user: {}", user.getEmail());
        auditService.recordAudit("PASSWORD_RESET", "USER", String.valueOf(user.getId()),
                user.getId(), user.getUsername(), "Password reset via OTP verification");

        return ResponseEntity.ok(Map.of("message", "Password has been reset successfully. You can now log in with your new password."));
    }

    // ==========================================
    // GOOGLE IDENTITY SERVICES / OAUTH SSO
    // ==========================================

    @PostMapping("/google/verify")
    public ResponseEntity<?> verifyGoogleLogin(@RequestBody GoogleVerifyRequest request) {
        log.info("Received Google Identity verification request for email: {} (Session: {})", request.email(), request.sessionId());

        if (request.email() == null || request.email().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("status", "ERROR", "message", "Email is required"));
        }

        String email = request.email().trim().toLowerCase();

        // Enforce @thapar.edu domain constraint
        if (!email.endsWith("@thapar.edu")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("status", "ERROR", "message", "Access restricted: Only @thapar.edu accounts are authorized."));
        }

        try {
            // Check if user already exists
            User user = userRepository.findByEmail(email).orElse(null);

            if (user == null) {
                // First-time registration through Google SSO
                user = new User();
                String username = email.split("@")[0];
                user.setUsername(username);
                user.setEmail(email);
                user.setFullName(request.fullName() != null && !request.fullName().isBlank() ? request.fullName() : username);
                user.setDepartment("Computer Science & Engineering");
                user.setRole(Role.STUDENT); // New Google registrations receive STUDENT role
                user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString())); // Secure random password
                user = userRepository.save(user);
                log.info("Auto-registered new student via Google SSO: {} (ID: {})", user.getEmail(), user.getId());
            }

            // Generate JWT Token
            String token = jwtUtil.generateToken(user);
            AuthResponse response = new AuthResponse(
                    token,
                    user.getId(),
                    user.getUsername(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getDepartment(),
                    user.getRole()
            );

            // Store in session map for JavaFX client to retrieve
            if (request.sessionId() != null && !request.sessionId().isBlank()) {
                googleAuthSessions.put(request.sessionId(), response);
            }

            auditService.recordAudit("GOOGLE_SSO_LOGIN", "USER", String.valueOf(user.getId()),
                    user.getId(), user.getUsername(), "Successful Google Identity SSO authentication");

            return ResponseEntity.ok(Map.of("status", "SUCCESS", "message", "Authenticated successfully"));
        } catch (Exception ex) {
            log.error("Google authentication failed: {}", ex.getMessage(), ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "ERROR", "message", "Google verification failed: " + ex.getMessage()));
        }
    }

    @GetMapping("/google/poll")
    public ResponseEntity<?> pollGoogleSession(@RequestParam(name = "session") String sessionId) {
        if (sessionId == null || !googleAuthSessions.containsKey(sessionId)) {
            return ResponseEntity.noContent().build();
        }
        AuthResponse response = googleAuthSessions.remove(sessionId);
        return ResponseEntity.ok(response);
    }
}
