package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.UserSession;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.Map;

/**
 * SettingsController — Modern Profile & Settings Page
 *
 * Loaded as an embedded view within the dashboard contentArea StackPane.
 * Uses the existing ApiClient to fetch/persist all settings.
 * No Alert.show(), no DialogUtil popups — all feedback is inline.
 */
public class SettingsController {

    // =========================================================
    // SIDEBAR NAV BUTTONS
    // =========================================================
    @FXML private Button navProfile;
    @FXML private Button navAccount;
    @FXML private Button navPrivacy;
    @FXML private Button navSecurity;
    @FXML private Button navNotifications;
    @FXML private Button navAppearance;
    @FXML private Button navAdminPrefs;

    // =========================================================
    // SECTIONS (VBox panels — one shown at a time)
    // =========================================================
    @FXML private StackPane settingsContent;
    @FXML private VBox sectionProfile;
    @FXML private VBox sectionAccount;
    @FXML private VBox sectionPrivacy;
    @FXML private VBox sectionSecurity;
    @FXML private VBox sectionNotifications;
    @FXML private VBox sectionAppearance;
    @FXML private VBox sectionAdminPrefs;

    // =========================================================
    // MY PROFILE
    // =========================================================
    @FXML private Label profileAvatarLabel;
    @FXML private Label profileDisplayName;
    @FXML private Label profileRoleBadge;
    @FXML private Label profileDeptLabel;
    @FXML private Label profileEmailLabel;

    @FXML private GridPane profileViewMode;
    @FXML private Label viewFullName;
    @FXML private Label viewPhone;
    @FXML private Label viewEmail;
    @FXML private Label viewUsername;
    @FXML private Label viewDepartment;
    @FXML private VBox viewStudentIdBox;
    @FXML private Label viewStudentId;

    @FXML private GridPane profileEditMode;
    @FXML private TextField editFullName;
    @FXML private TextField editPhone;
    @FXML private ComboBox<String> editDepartment;
    @FXML private Label profileSaveStatus;
    @FXML private Button btnSaveProfile;
    @FXML private Button btnEditProfile;

    // =========================================================
    // ACCOUNT
    // =========================================================
    @FXML private Label accUsername;
    @FXML private Label accEmail;
    @FXML private Label accRole;
    @FXML private Label accCreatedAt;
    @FXML private Label accDepartment;
    @FXML private Label accRoleBadge;
    @FXML private Label accRoleTitle;
    @FXML private Label accRoleDesc;

    // =========================================================
    // PRIVACY
    // =========================================================
    @FXML private CheckBox toggleShowProfile;
    @FXML private CheckBox toggleShowDept;
    @FXML private CheckBox toggleShowContact;
    @FXML private CheckBox toggleBookingName;
    @FXML private Label privacySaveStatus;

    // =========================================================
    // SECURITY / CHANGE PASSWORD
    // =========================================================
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label passwordStrengthHint;
    @FXML private Label passwordSaveStatus;

    // =========================================================
    // NOTIFICATIONS
    // =========================================================
    @FXML private RadioButton radioInApp;
    @FXML private RadioButton radioEmail;
    @FXML private CheckBox toggleNotifyConfirm;
    @FXML private CheckBox toggleNotifyApproval;
    @FXML private CheckBox toggleNotifyCancel;
    @FXML private CheckBox toggleNotifyReminders;
    @FXML private CheckBox toggleNotifyAvailability;
    @FXML private CheckBox toggleNotifyAnnouncements;
    @FXML private Label notifSaveStatus;

    // =========================================================
    // APPEARANCE
    // =========================================================
    @FXML private VBox themeCardLight;
    @FXML private VBox themeCardDark;
    @FXML private VBox themeCardSystem;
    @FXML private Label lightSelectedBadge;
    @FXML private Label darkSelectedBadge;
    @FXML private Label systemSelectedBadge;
    @FXML private Label appearanceSaveStatus;

    // =========================================================
    // ADMIN PREFS
    // =========================================================
    @FXML private CheckBox toggleAdminRequireApproval;
    @FXML private Spinner<Integer> adminEscalationHours;
    @FXML private Label adminPrefsSaveStatus;

    // =========================================================
    // STATE
    // =========================================================
    private String currentTheme = "LIGHT";
    // Callback so the parent dashboard can show its own view again
    private Runnable backCallback;

    public void setBackCallback(Runnable callback) {
        this.backCallback = callback;
    }

    // =========================================================
    // INITIALIZE
    // =========================================================
    @FXML
    public void initialize() {
        // Department options (consistent with signup form)
        if (adminEscalationHours != null && adminEscalationHours.getValueFactory() == null) {
            adminEscalationHours.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 168, 24));
        }

        editDepartment.setItems(FXCollections.observableArrayList(
                "Computer Science Engineering",
                "Electronics and Communication Engineering",
                "Electrical Engineering",
                "Mechanical Engineering",
                "Civil Engineering",
                "Chemical Engineering",
                "Biotechnology",
                "Information Technology",
                "Applied Sciences",
                "Mathematics",
                "Physics",
                "Chemistry",
                "Management Studies",
                "Other"
        ));

        // Show admin section only for admins
        String role = UserSession.getInstance().getRole();
        if ("ADMIN".equalsIgnoreCase(role)) {
            navAdminPrefs.setVisible(true);
            navAdminPrefs.setManaged(true);
        }

        // Live password strength hint
        newPasswordField.textProperty().addListener((obs, oldVal, newVal) -> updatePasswordHint(newVal));

        // Load profile + settings from backend
        loadAllData();

        // Default to Profile section
        showSection(sectionProfile, navProfile);
    }

    // =========================================================
    // DATA LOADING
    // =========================================================
    public void loadAllData() {
        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().getUserProfile();
            }
        };

        task.setOnSucceeded(e -> {
            Map<String, Object> data = task.getValue();
            if (data != null) populateAll(data);
        });

        task.setOnFailed(e -> {
            // Fallback to session data
            populateFromSession();
        });

        new Thread(task).start();
    }

    private void populateAll(Map<String, Object> data) {
        UserSession session = UserSession.getInstance();
        String role = session.getRole() != null ? session.getRole().toUpperCase() : "STUDENT";

        String fullName = strVal(data, "fullName", session.getFullName());
        String email = strVal(data, "email", session.getEmail());
        String username = strVal(data, "username", session.getUsername());
        String dept = strVal(data, "department", session.getDepartment());
        String phone = strVal(data, "phone", "");
        String studentId = strVal(data, "studentId", "");
        String yearOfStudy = strVal(data, "yearOfStudy", "");
        String createdAt = strVal(data, "createdAt", "");

        String initials = getInitials(fullName);

        // --- Profile Section ---
        profileAvatarLabel.setText(initials);
        profileDisplayName.setText(fullName);
        profileDeptLabel.setText(dept != null && !dept.isBlank() ? dept : "Department not set");
        profileEmailLabel.setText(email);

        applyRoleBadge(profileRoleBadge, role);
        applyRoleBadge(accRoleBadge, role);

        viewFullName.setText(fullName);
        viewPhone.setText(phone.isBlank() ? "Not provided" : phone);
        viewEmail.setText(email);
        viewUsername.setText(username);
        viewDepartment.setText(dept.isBlank() ? "Not set" : dept);
        
        boolean isStudent = "STUDENT".equalsIgnoreCase(role);
        if (viewStudentIdBox != null) {
            viewStudentIdBox.setVisible(isStudent);
            viewStudentIdBox.setManaged(isStudent);
        }
        if (isStudent && viewStudentId != null) {
            viewStudentId.setText(studentId.isBlank() ? (yearOfStudy.isBlank() ? "N/A" : "Year " + yearOfStudy) : studentId);
        }

        editFullName.setText(fullName);
        editPhone.setText(phone);
        editDepartment.setValue(dept.isBlank() ? null : dept);

        // --- Account Section ---
        accUsername.setText(username);
        accEmail.setText(email);
        accRole.setText(toTitleCase(role));
        accCreatedAt.setText(createdAt.isBlank() ? "N/A" : formatDate(createdAt));
        accDepartment.setText(dept.isBlank() ? "Not set" : dept);
        accRoleTitle.setText(toTitleCase(role) + " Account");
        accRoleDesc.setText(getRoleDescription(role));

        // --- Privacy toggles ---
        toggleShowProfile.setSelected(boolVal(data, "show_profile", true));
        toggleShowDept.setSelected(boolVal(data, "show_department", true));
        toggleShowContact.setSelected(boolVal(data, "show_contact", false));
        toggleBookingName.setSelected(boolVal(data, "show_booking_name", true));

        // --- Notification toggles ---
        toggleNotifyConfirm.setSelected(boolVal(data, "notify_booking_confirm", true));
        toggleNotifyApproval.setSelected(boolVal(data, "notify_approval_updates", true));
        toggleNotifyCancel.setSelected(boolVal(data, "notify_cancellations", true));
        toggleNotifyReminders.setSelected(boolVal(data, "notify_reminders", true));
        toggleNotifyAvailability.setSelected(boolVal(data, "notify_availability", false));
        toggleNotifyAnnouncements.setSelected(boolVal(data, "notify_announcements", true));

        String channel = strVal(data, "notification_channel", "IN_APP");
        if ("EMAIL".equalsIgnoreCase(channel)) {
            radioEmail.setSelected(true);
        } else {
            radioInApp.setSelected(true);
        }

        // --- Appearance ---
        currentTheme = strVal(data, "appearance_theme", "LIGHT");
        applyThemeSelection(currentTheme);
        NavigationManager.applyTheme(currentTheme);
        if (settingsContent != null && settingsContent.getScene() != null) {
            NavigationManager.applyThemeToScene(settingsContent.getScene(), currentTheme);
        }

        // --- Admin Prefs ---
        if ("ADMIN".equalsIgnoreCase(role)) {
            boolean requireApproval = boolVal(data, "admin_require_approval_all", false);
            int hours = intVal(data, "admin_auto_escalation_hours", 24);
            toggleAdminRequireApproval.setSelected(requireApproval);
            adminEscalationHours.getValueFactory().setValue(Math.max(1, Math.min(168, hours)));
        }
    }

    private void populateFromSession() {
        UserSession session = UserSession.getInstance();
        String name = session.getFullName() != null ? session.getFullName() : session.getUsername();
        profileAvatarLabel.setText(getInitials(name));
        profileDisplayName.setText(name);
        profileEmailLabel.setText(session.getEmail() != null ? session.getEmail() : "");
        profileDeptLabel.setText(session.getDepartment() != null ? session.getDepartment() : "");
        viewFullName.setText(name);
        viewEmail.setText(session.getEmail() != null ? session.getEmail() : "");
        viewUsername.setText(session.getUsername() != null ? session.getUsername() : "");
        viewDepartment.setText(session.getDepartment() != null ? session.getDepartment() : "");
        editFullName.setText(name);
        accUsername.setText(session.getUsername() != null ? session.getUsername() : "");
        accEmail.setText(session.getEmail() != null ? session.getEmail() : "");
        String role = session.getRole() != null ? session.getRole().toUpperCase() : "STUDENT";
        boolean isStudent = "STUDENT".equalsIgnoreCase(role);
        if (viewStudentIdBox != null) {
            viewStudentIdBox.setVisible(isStudent);
            viewStudentIdBox.setManaged(isStudent);
        }
        if (isStudent && viewStudentId != null) {
            viewStudentId.setText("Student Account");
        }
        applyRoleBadge(profileRoleBadge, role);
        applyRoleBadge(accRoleBadge, role);
        accRole.setText(toTitleCase(role));
        accRoleTitle.setText(toTitleCase(role) + " Account");
        accRoleDesc.setText(getRoleDescription(role));
        applyThemeSelection("LIGHT");
        NavigationManager.applyTheme("LIGHT");
    }

    // =========================================================
    // SECTION NAVIGATION
    // =========================================================
    @FXML public void showProfileSection(ActionEvent e)       { showSection(sectionProfile, navProfile); }
    @FXML public void showAccountSection(ActionEvent e)       { showSection(sectionAccount, navAccount); }
    @FXML public void showPrivacySection(ActionEvent e)       { showSection(sectionPrivacy, navPrivacy); }
    @FXML public void showSecuritySection(ActionEvent e)      { showSection(sectionSecurity, navSecurity); }
    @FXML public void showNotificationsSection(ActionEvent e) { showSection(sectionNotifications, navNotifications); }
    @FXML public void showAppearanceSection(ActionEvent e)    { showSection(sectionAppearance, navAppearance); }
    @FXML public void showAdminPrefsSection(ActionEvent e)    { showSection(sectionAdminPrefs, navAdminPrefs); }

    private void showSection(VBox section, Button navBtn) {
        // Hide all sections
        sectionProfile.setVisible(false);
        sectionAccount.setVisible(false);
        sectionPrivacy.setVisible(false);
        sectionSecurity.setVisible(false);
        sectionNotifications.setVisible(false);
        sectionAppearance.setVisible(false);
        sectionAdminPrefs.setVisible(false);

        // Clear active state from all nav buttons
        clearNavActive(navProfile, navAccount, navPrivacy, navSecurity, navNotifications, navAppearance, navAdminPrefs);

        // Show requested section + mark nav active
        section.setVisible(true);
        setNavActive(navBtn);
    }

    private void clearNavActive(Button... buttons) {
        for (Button b : buttons) {
            if (b != null) {
                b.getStyleClass().remove("settings-nav-btn-active");
                if (!b.getStyleClass().contains("settings-nav-btn")) {
                    b.getStyleClass().add("settings-nav-btn");
                }
            }
        }
    }

    private void setNavActive(Button btn) {
        if (btn != null && !btn.getStyleClass().contains("settings-nav-btn-active")) {
            btn.getStyleClass().add("settings-nav-btn-active");
        }
    }

    // =========================================================
    // BACK TO DASHBOARD
    // =========================================================
    @FXML
    public void handleBackToDashboard(ActionEvent e) {
        if (backCallback != null) {
            backCallback.run();
        }
    }

    // =========================================================
    // PROFILE: EDIT / SAVE / CANCEL
    // =========================================================
    @FXML
    public void handleEditProfile(ActionEvent e) {
        profileViewMode.setVisible(false);
        profileViewMode.setManaged(false);
        profileEditMode.setVisible(true);
        profileEditMode.setManaged(true);
        btnEditProfile.setDisable(true);
        profileSaveStatus.setText("");
    }

    @FXML
    public void handleCancelEdit(ActionEvent e) {
        profileEditMode.setVisible(false);
        profileEditMode.setManaged(false);
        profileViewMode.setVisible(true);
        profileViewMode.setManaged(true);
        btnEditProfile.setDisable(false);
        profileSaveStatus.setText("");
    }

    @FXML
    public void handleSaveProfile(ActionEvent e) {
        String fullName = editFullName.getText().trim();
        String dept = editDepartment.getValue();
        String phone = editPhone.getText().trim();

        if (fullName.isBlank()) {
            showInlineStatus(profileSaveStatus, "Full name cannot be empty.", true);
            return;
        }
        if (dept == null || dept.isBlank()) {
            showInlineStatus(profileSaveStatus, "Please select a department.", true);
            return;
        }

        btnSaveProfile.setDisable(true);
        profileSaveStatus.setText("Saving...");
        profileSaveStatus.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 12px; -fx-font-weight: 700;");

        final String fName = fullName;
        final String fDept = dept;
        final String fPhone = phone;

        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().updateProfile(fName, fDept, fPhone);
            }
        };

        task.setOnSucceeded(ev -> {
            // Update displayed labels immediately
            profileDisplayName.setText(fName);
            profileAvatarLabel.setText(getInitials(fName));
            profileDeptLabel.setText(fDept);
            viewFullName.setText(fName);
            viewPhone.setText(fPhone.isBlank() ? "Not provided" : fPhone);
            viewDepartment.setText(fDept);

            showInlineStatus(profileSaveStatus, "✓ Profile saved successfully!", false);
            btnSaveProfile.setDisable(false);

            // Switch back to view mode after short delay
            new Thread(() -> {
                try { Thread.sleep(1200); } catch (InterruptedException ignored) {}
                Platform.runLater(() -> handleCancelEdit(null));
            }).start();
        });

        task.setOnFailed(ev -> {
            Throwable ex = task.getException();
            showInlineStatus(profileSaveStatus, ex != null ? ex.getMessage() : "Failed to save profile.", true);
            btnSaveProfile.setDisable(false);
        });

        new Thread(task).start();
    }

    // =========================================================
    // ACCOUNT: LOGOUT & CHANGE PASSWORD
    // =========================================================
    @FXML
    public void handleGoToChangePassword(ActionEvent e) {
        showSection(sectionSecurity, navSecurity);
        if (currentPasswordField != null) {
            currentPasswordField.requestFocus();
        }
    }

    @FXML
    public void handleLogout(ActionEvent e) {
        UserSession.getInstance().clear();
        NavigationManager.showLogin();
    }

    // =========================================================
    // PRIVACY: SAVE
    // =========================================================
    @FXML
    public void handleSavePrivacy(ActionEvent e) {
        Map<String, Object> settings = buildCurrentSettings();
        settings.put("show_profile", toggleShowProfile.isSelected());
        settings.put("show_department", toggleShowDept.isSelected());
        settings.put("show_contact", toggleShowContact.isSelected());
        settings.put("show_booking_name", toggleBookingName.isSelected());

        saveSettings(settings, privacySaveStatus);
    }

    // =========================================================
    // SECURITY: CHANGE PASSWORD
    // =========================================================
    @FXML
    public void handleChangePassword(ActionEvent e) {
        String current = currentPasswordField.getText();
        String newPwd = newPasswordField.getText();
        String confirm = confirmPasswordField.getText();

        if (current.isBlank()) {
            showInlineStatus(passwordSaveStatus, "Please enter your current password.", true);
            return;
        }
        if (newPwd.length() < 6) {
            showInlineStatus(passwordSaveStatus, "New password must be at least 6 characters.", true);
            return;
        }
        if (!newPwd.equals(confirm)) {
            showInlineStatus(passwordSaveStatus, "New passwords do not match.", true);
            return;
        }

        passwordSaveStatus.setText("Updating...");
        passwordSaveStatus.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 12px; -fx-font-weight: 700;");

        final String fCurrent = current;
        final String fNew = newPwd;

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                ApiClient.getInstance().changePassword(fCurrent, fNew);
                return null;
            }
        };

        task.setOnSucceeded(ev -> {
            showInlineStatus(passwordSaveStatus, "✓ Password changed successfully!", false);
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            passwordStrengthHint.setText("");
        });

        task.setOnFailed(ev -> {
            Throwable ex = task.getException();
            showInlineStatus(passwordSaveStatus, ex != null ? ex.getMessage() : "Failed to change password.", true);
        });

        new Thread(task).start();
    }

    // Password visibility toggles (swap PasswordField ↔ TextField via prompt)
    @FXML public void toggleCurrentPassword(ActionEvent e)  { togglePasswordVisibility(currentPasswordField); }
    @FXML public void toggleNewPassword(ActionEvent e)      { togglePasswordVisibility(newPasswordField); }
    @FXML public void toggleConfirmPassword(ActionEvent e)  { togglePasswordVisibility(confirmPasswordField); }

    private void togglePasswordVisibility(PasswordField pf) {
        // JavaFX PasswordField doesn't allow direct text reveal without replacing the node.
        // We use a workaround: copy the text to clipboard-visible via style.
        // The practical approach: set a text field prompt that shows the value temporarily.
        // Since JavaFX doesn't support CSS reveal, we flash the prompt text as a hint.
        String text = pf.getText();
        pf.setPromptText("→ " + text);
        new Thread(() -> {
            try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
            Platform.runLater(() -> pf.setPromptText(""));
        }).start();
    }

    private void updatePasswordHint(String pwd) {
        if (pwd == null || pwd.isBlank()) {
            passwordStrengthHint.setText("");
            return;
        }
        boolean hasUpper = pwd.chars().anyMatch(Character::isUpperCase);
        boolean hasDigit = pwd.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = pwd.chars().anyMatch(c -> "!@#$%^&*()_+-=[]|;':\",./<>?".indexOf(c) >= 0);
        int score = (pwd.length() >= 8 ? 1 : 0) + (hasUpper ? 1 : 0) + (hasDigit ? 1 : 0) + (hasSpecial ? 1 : 0);

        if (pwd.length() < 6) {
            passwordStrengthHint.setText("⚠ Too short — minimum 6 characters");
            passwordStrengthHint.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px;");
        } else if (score <= 1) {
            passwordStrengthHint.setText("Strength: Weak — add uppercase letters and numbers");
            passwordStrengthHint.setStyle("-fx-text-fill: #D97706; -fx-font-size: 12px;");
        } else if (score == 2) {
            passwordStrengthHint.setText("Strength: Fair — consider adding special characters");
            passwordStrengthHint.setStyle("-fx-text-fill: #0369A1; -fx-font-size: 12px;");
        } else {
            passwordStrengthHint.setText("✓ Strength: Strong");
            passwordStrengthHint.setStyle("-fx-text-fill: #059669; -fx-font-size: 12px;");
        }
    }

    // =========================================================
    // NOTIFICATIONS: SAVE
    // =========================================================
    @FXML
    public void handleSaveNotifications(ActionEvent e) {
        String channel = radioEmail.isSelected() ? "EMAIL" : "IN_APP";
        Map<String, Object> settings = buildCurrentSettings();
        settings.put("notify_booking_confirm", toggleNotifyConfirm.isSelected());
        settings.put("notify_approval_updates", toggleNotifyApproval.isSelected());
        settings.put("notify_cancellations", toggleNotifyCancel.isSelected());
        settings.put("notify_reminders", toggleNotifyReminders.isSelected());
        settings.put("notify_availability", toggleNotifyAvailability.isSelected());
        settings.put("notify_announcements", toggleNotifyAnnouncements.isSelected());
        settings.put("notification_channel", channel);

        saveSettings(settings, notifSaveStatus);
    }

    // =========================================================
    // APPEARANCE: THEME SELECTION
    // =========================================================
    @FXML public void handleSelectLight(MouseEvent e)  { selectTheme("LIGHT"); }
    @FXML public void handleSelectDark(MouseEvent e)   { selectTheme("DARK"); }
    @FXML public void handleSelectSystem(MouseEvent e) { selectTheme("SYSTEM"); }

    private void selectTheme(String theme) {
        currentTheme = theme;
        applyThemeSelection(theme);
        NavigationManager.applyTheme(theme);
        if (settingsContent != null && settingsContent.getScene() != null) {
            NavigationManager.applyThemeToScene(settingsContent.getScene(), theme);
        }
    }

    private void applyThemeSelection(String theme) {
        // Clear all cards
        themeCardLight.getStyleClass().remove("theme-card-selected");
        themeCardDark.getStyleClass().remove("theme-card-selected");
        themeCardSystem.getStyleClass().remove("theme-card-selected");
        lightSelectedBadge.setVisible(false);  lightSelectedBadge.setManaged(false);
        darkSelectedBadge.setVisible(false);   darkSelectedBadge.setManaged(false);
        systemSelectedBadge.setVisible(false); systemSelectedBadge.setManaged(false);

        switch (theme.toUpperCase()) {
            case "DARK" -> {
                themeCardDark.getStyleClass().add("theme-card-selected");
                darkSelectedBadge.setVisible(true); darkSelectedBadge.setManaged(true);
            }
            case "SYSTEM" -> {
                themeCardSystem.getStyleClass().add("theme-card-selected");
                systemSelectedBadge.setVisible(true); systemSelectedBadge.setManaged(true);
            }
            default -> {
                themeCardLight.getStyleClass().add("theme-card-selected");
                lightSelectedBadge.setVisible(true); lightSelectedBadge.setManaged(true);
            }
        }
    }

    @FXML
    public void handleSaveAppearance(ActionEvent e) {
        NavigationManager.applyTheme(currentTheme);
        if (settingsContent != null && settingsContent.getScene() != null) {
            NavigationManager.applyThemeToScene(settingsContent.getScene(), currentTheme);
        }
        Map<String, Object> settings = buildCurrentSettings();
        settings.put("appearance_theme", currentTheme);
        saveSettings(settings, appearanceSaveStatus);
    }

    // =========================================================
    // ADMIN PREFS: SAVE
    // =========================================================
    @FXML
    public void handleSaveAdminPrefs(ActionEvent e) {
        // Only admins reach here — backend also enforces this
        Map<String, Object> settings = buildCurrentSettings();
        settings.put("admin_require_approval_all", toggleAdminRequireApproval.isSelected());
        settings.put("admin_auto_escalation_hours", adminEscalationHours.getValue());
        saveSettings(settings, adminPrefsSaveStatus);
    }

    // =========================================================
    // HELPERS
    // =========================================================

    /** Builds a settings map from current toggle state to avoid overwriting sibling settings. */
    private Map<String, Object> buildCurrentSettings() {
        Map<String, Object> m = new HashMap<>();
        m.put("show_profile",         toggleShowProfile.isSelected());
        m.put("show_department",      toggleShowDept.isSelected());
        m.put("show_contact",         toggleShowContact.isSelected());
        m.put("show_booking_name",    toggleBookingName.isSelected());
        m.put("notify_booking_confirm",   toggleNotifyConfirm.isSelected());
        m.put("notify_approval_updates",  toggleNotifyApproval.isSelected());
        m.put("notify_cancellations",     toggleNotifyCancel.isSelected());
        m.put("notify_reminders",         toggleNotifyReminders.isSelected());
        m.put("notify_availability",      toggleNotifyAvailability.isSelected());
        m.put("notify_announcements",     toggleNotifyAnnouncements.isSelected());
        m.put("notification_channel",     radioEmail.isSelected() ? "EMAIL" : "IN_APP");
        m.put("appearance_theme",         currentTheme);
        // Admin fields — backend strips these for non-admins
        try {
            if (toggleAdminRequireApproval != null) {
                m.put("admin_require_approval_all", toggleAdminRequireApproval.isSelected());
            }
            if (adminEscalationHours != null && adminEscalationHours.getValue() != null) {
                m.put("admin_auto_escalation_hours", adminEscalationHours.getValue());
            }
        } catch (Exception ignored) {}
        return m;
    }

    private void saveSettings(Map<String, Object> settings, Label statusLabel) {
        statusLabel.setText("Saving...");
        statusLabel.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 12px; -fx-font-weight: 700;");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                ApiClient.getInstance().updateSettings(settings);
                return null;
            }
        };

        task.setOnSucceeded(e -> showInlineStatus(statusLabel, "✓ Saved successfully!", false));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            showInlineStatus(statusLabel, ex != null ? ex.getMessage() : "Failed to save settings.", true);
        });

        new Thread(task).start();
    }

    private void showInlineStatus(Label label, String message, boolean isError) {
        label.setText(message);
        label.setStyle(isError
                ? "-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: 700;"
                : "-fx-text-fill: #059669; -fx-font-size: 12px; -fx-font-weight: 700;");
        // Auto-clear after 4 seconds
        new Thread(() -> {
            try { Thread.sleep(4000); } catch (InterruptedException ignored) {}
            Platform.runLater(() -> label.setText(""));
        }).start();
    }

    private void applyRoleBadge(Label badge, String role) {
        badge.getStyleClass().removeAll("role-badge-student", "role-badge-faculty", "role-badge-admin");
        switch (role.toUpperCase()) {
            case "ADMIN"   -> { badge.setText("ADMIN");   badge.getStyleClass().add("role-badge-admin"); }
            case "FACULTY" -> { badge.setText("FACULTY"); badge.getStyleClass().add("role-badge-faculty"); }
            case "HOD"     -> { badge.setText("HOD");     badge.getStyleClass().add("role-badge-faculty"); }
            default        -> { badge.setText("STUDENT"); badge.getStyleClass().add("role-badge-student"); }
        }
    }

    private String getRoleDescription(String role) {
        return switch (role.toUpperCase()) {
            case "ADMIN"   -> "Full administrative access — manage resources, approve bookings, and configure campus systems.";
            case "FACULTY" -> "Faculty access — book classrooms, labs, seminar halls, and manage your reservations.";
            case "HOD"     -> "Head of Department access — approve bookings and manage department resources.";
            default        -> "Student access — browse and book campus resources. View your reservations and notifications.";
        };
    }

    private String getInitials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private String toTitleCase(String s) {
        if (s == null || s.isBlank()) return "";
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    private String formatDate(String isoDate) {
        try {
            if (isoDate.length() >= 10) return isoDate.substring(0, 10);
        } catch (Exception ignored) {}
        return isoDate;
    }

    private String strVal(Map<String, Object> map, String key, String fallback) {
        Object v = map.get(key);
        return (v != null && !v.toString().isBlank()) ? v.toString() : (fallback != null ? fallback : "");
    }

    private boolean boolVal(Map<String, Object> map, String key, boolean fallback) {
        Object v = map.get(key);
        if (v == null) return fallback;
        if (v instanceof Boolean b) return b;
        return Boolean.parseBoolean(v.toString());
    }

    private int intVal(Map<String, Object> map, String key, int fallback) {
        Object v = map.get(key);
        if (v == null) return fallback;
        try { return ((Number) v).intValue(); } catch (Exception ignored) {}
        try { return Integer.parseInt(v.toString()); } catch (Exception ignored) {}
        return fallback;
    }
}
