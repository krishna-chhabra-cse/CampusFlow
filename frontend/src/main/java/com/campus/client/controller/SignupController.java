package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.util.DialogUtil;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for Institutional Signup (Student & Faculty).
 * Validates fields client-side, enforces @thapar.edu domain and role restrictions,
 * and calls backend API.
 */
public class SignupController {

    @FXML private RadioButton rbStudent;
    @FXML private RadioButton rbFaculty;
    @FXML private ToggleGroup roleGroup;

    @FXML private TextField fullNameField;
    @FXML private VBox studentIdBox;
    @FXML private Label studentIdLabel;
    @FXML private TextField studentIdField;
    @FXML private TextField emailField;
    @FXML private ComboBox<String> departmentCombo;
    @FXML private VBox yearBox;
    @FXML private ComboBox<String> yearCombo;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator loadingSpinner;
    @FXML private Button signupButton;

    @FXML
    public void initialize() {
        if (loadingSpinner != null) loadingSpinner.setVisible(false);
        statusLabel.setText("");
        handleRoleChange(null);
    }

    @FXML
    public void handleRoleChange(ActionEvent event) {
        boolean isFaculty = rbFaculty != null && rbFaculty.isSelected();
        if (isFaculty) {
            studentIdLabel.setText("Faculty ID (Optional)");
            studentIdField.setPromptText("e.g. FAC-CSE-102");
            yearBox.setVisible(false);
            yearBox.setManaged(false);
        } else {
            studentIdLabel.setText("Student ID / Roll Number");
            studentIdField.setPromptText("e.g. 102103001");
            yearBox.setVisible(true);
            yearBox.setManaged(true);
        }
    }

    @FXML
    public void handleSignup(ActionEvent event) {
        statusLabel.setStyle("-fx-text-fill: #DC2626;");
        statusLabel.setText("");

        boolean isFaculty = rbFaculty != null && rbFaculty.isSelected();
        String selectedRole = isFaculty ? "FACULTY" : "STUDENT";

        String fullName = fullNameField.getText().trim();
        String studentId = studentIdField.getText().trim();
        String email = emailField.getText().trim();
        String department = departmentCombo.getValue();
        String year = yearCombo.getValue();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // Validation
        if (fullName.isEmpty() || email.isEmpty() || department == null || password.isEmpty() || confirmPassword.isEmpty()) {
            statusLabel.setText("Please fill in all required fields.");
            return;
        }

        if (!isFaculty) {
            if (studentId.isEmpty()) {
                statusLabel.setText("Student ID is required for student registration.");
                return;
            }
            if (year == null || year.isBlank()) {
                statusLabel.setText("Please select your Year of Study.");
                return;
            }
        }

        if (!email.toLowerCase().endsWith("@thapar.edu")) {
            statusLabel.setText("Only @thapar.edu institutional email addresses are allowed.");
            return;
        }

        if (password.length() < 6) {
            statusLabel.setText("Password must be at least 6 characters.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            statusLabel.setText("Passwords do not match.");
            return;
        }

        signupButton.setDisable(true);
        if (loadingSpinner != null) loadingSpinner.setVisible(true);
        statusLabel.setStyle("-fx-text-fill: #64748B;");
        statusLabel.setText("Creating your " + selectedRole.toLowerCase() + " account...");

        Map<String, String> data = new LinkedHashMap<>();
        data.put("fullName", fullName);
        data.put("studentId", studentId.isEmpty() ? null : studentId);
        data.put("email", email);
        data.put("department", department);
        data.put("yearOfStudy", isFaculty ? "Faculty Member" : year);
        data.put("password", password);
        data.put("role", selectedRole);

        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().signup(data);
            }
        };

        task.setOnSucceeded(e -> {
            signupButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            DialogUtil.showInfo("Account Created Successfully",
                    "Welcome to CampusFlow!\n\nYour institutional " + selectedRole + " account has been activated.\n" +
                    "You can now sign in using " + email);
            NavigationManager.showLogin();
        });

        task.setOnFailed(e -> {
            signupButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            statusLabel.setStyle("-fx-text-fill: #DC2626;");
            Throwable ex = task.getException();
            String msg = ex != null ? ex.getMessage() : "Signup failed. Please try again.";
            if (msg.contains("Connection refused") || msg.contains("connect")) {
                statusLabel.setText("Backend server not running! Please start the Spring Boot backend on port 8080.");
            } else {
                statusLabel.setText(msg);
            }
        });

        new Thread(task).start();
    }

    @FXML
    public void handleBackToLogin(ActionEvent event) {
        NavigationManager.showLogin();
    }
}
