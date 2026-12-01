package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.util.DialogUtil;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.Map;

/**
 * Controller for the Forgot Password page.
 * Two-step flow: 1) Request OTP via email  2) Enter OTP + new password to reset.
 * Demonstrates Topic 13: JavaFX Event-Driven Programming with background Task execution.
 */
public class ForgotPasswordController {

    @FXML private VBox step1Container;
    @FXML private VBox step2Container;
    @FXML private TextField emailField;
    @FXML private TextField otpField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator loadingSpinner;
    @FXML private Button sendOtpButton;
    @FXML private Button resetButton;

    private String savedEmail;

    @FXML
    public void initialize() {
        if (loadingSpinner != null) loadingSpinner.setVisible(false);
        step2Container.setVisible(false);
        step2Container.setManaged(false);
        statusLabel.setText("");
    }

    @FXML
    public void handleSendOtp(ActionEvent event) {
        statusLabel.setText("");
        statusLabel.setStyle("-fx-text-fill: #DC2626;");
        String email = emailField.getText().trim();

        if (email.isEmpty()) {
            statusLabel.setText("Please enter your email address.");
            return;
        }
        if (!email.toLowerCase().endsWith("@thapar.edu")) {
            statusLabel.setText("Only @thapar.edu email addresses are supported.");
            return;
        }

        savedEmail = email;
        sendOtpButton.setDisable(true);
        if (loadingSpinner != null) loadingSpinner.setVisible(true);
        statusLabel.setStyle("-fx-text-fill: #6B7280;");
        statusLabel.setText("Sending verification code...");

        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().forgotPassword(email);
            }
        };

        task.setOnSucceeded(e -> {
            sendOtpButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            statusLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: 600; -fx-font-size: 12px;");
            statusLabel.setText("✓ OTP generated! Check the server console for your 6-digit code.");
            step1Container.setVisible(false);
            step1Container.setManaged(false);
            step2Container.setVisible(true);
            step2Container.setManaged(true);
        });

        task.setOnFailed(e -> {
            sendOtpButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            statusLabel.setStyle("-fx-text-fill: #DC2626;");
            Throwable ex = task.getException();
            statusLabel.setText(ex != null ? ex.getMessage() : "Failed to send OTP.");
        });

        new Thread(task).start();
    }

    @FXML
    public void handleResetPassword(ActionEvent event) {
        statusLabel.setStyle("-fx-text-fill: #DC2626;");
        String otp = otpField.getText().trim();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (otp.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            statusLabel.setText("All fields are required.");
            return;
        }
        if (newPassword.length() < 6) {
            statusLabel.setText("Password must be at least 6 characters.");
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            statusLabel.setText("Passwords do not match.");
            return;
        }

        resetButton.setDisable(true);
        if (loadingSpinner != null) loadingSpinner.setVisible(true);
        statusLabel.setStyle("-fx-text-fill: #6B7280;");
        statusLabel.setText("Resetting password...");

        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().resetPassword(savedEmail, otp, newPassword);
            }
        };

        task.setOnSucceeded(e -> {
            resetButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            DialogUtil.showInfo("Password Reset Successful",
                    "Your password has been reset successfully!\n\n" +
                    "You can now sign in with your new password.");
            NavigationManager.showLogin();
        });

        task.setOnFailed(e -> {
            resetButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            statusLabel.setStyle("-fx-text-fill: #DC2626;");
            Throwable ex = task.getException();
            statusLabel.setText(ex != null ? ex.getMessage() : "Password reset failed.");
        });

        new Thread(task).start();
    }

    @FXML
    public void handleBackToLogin(ActionEvent event) {
        NavigationManager.showLogin();
    }
}
