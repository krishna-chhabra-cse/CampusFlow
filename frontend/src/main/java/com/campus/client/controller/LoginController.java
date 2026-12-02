package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.util.DialogUtil;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.awt.Desktop;
import java.net.URI;
import java.util.UUID;

/**
 * Controller for LoginPage with modern enterprise UX features:
 * - Password Show/Hide toggle
 * - Loading indicator during authentication
 * - Navigation to Signup and Forgot Password pages
 * Demonstrates Topic 13: JavaFX Event-Driven Programming with background Task execution.
 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordTextField;
    @FXML private Button togglePasswordButton;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private Label statusLabel;
    @FXML private Button loginButton;
    @FXML private ProgressIndicator loadingSpinner;

    private boolean isPasswordVisible = false;

    @FXML
    public void initialize() {
        usernameField.setText("abc_be24+clerk_test@thapar.edu");
        passwordField.setText("password123");
        passwordTextField.setText("password123");

        // Sync text between password fields
        passwordField.textProperty().addListener((obs, oldV, newV) -> {
            if (!isPasswordVisible) passwordTextField.setText(newV);
        });
        passwordTextField.textProperty().addListener((obs, oldV, newV) -> {
            if (isPasswordVisible) passwordField.setText(newV);
        });

        if (loadingSpinner != null) {
            loadingSpinner.setVisible(false);
        }
    }

    @FXML
    public void handleGoogleLogin(ActionEvent event) {
        String sessionId = UUID.randomUUID().toString();
        String ssoUrl = com.campus.client.api.ApiClient.SERVER_URL + "/google-sso.html?session=" + sessionId;

        statusLabel.setStyle("-fx-text-fill: #1E3A8A; -fx-font-weight: 600;");
        statusLabel.setText("🌐 Opening Google Sign-In in your browser...");
        if (loadingSpinner != null) loadingSpinner.setVisible(true);
        loginButton.setDisable(true);

        // Open user's real default browser (Chrome/Edge)
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(ssoUrl));
            } else {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", ssoUrl).start();
            }
        } catch (Exception ex) {
            statusLabel.setStyle("-fx-text-fill: #DC2626;");
            statusLabel.setText("Could not open browser. Please visit: " + ssoUrl);
            loginButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            return;
        }

        // Start background polling task waiting for browser OAuth completion
        Task<Boolean> pollTask = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                // Poll up to 120 seconds (120 attempts)
                for (int i = 0; i < 120; i++) {
                    if (isCancelled()) return false;
                    Thread.sleep(1000);
                    try {
                        boolean authenticated = ApiClient.getInstance().pollGoogleAuth(sessionId);
                        if (authenticated) {
                            return true;
                        }
                    } catch (Exception ignored) {
                        // Backend might still be starting or network momentary hitch
                    }
                }
                return false;
            }
        };

        pollTask.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            if (pollTask.getValue()) {
                NavigationManager.showDashboardByRole();
            } else {
                statusLabel.setStyle("-fx-text-fill: #DC2626;");
                statusLabel.setText("Google authentication timed out. Please try again.");
            }
        });

        pollTask.setOnFailed(e -> {
            loginButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            statusLabel.setStyle("-fx-text-fill: #DC2626;");
            statusLabel.setText("Authentication failed. Please try again.");
        });

        Thread pollThread = new Thread(pollTask);
        pollThread.setDaemon(true);
        pollThread.start();
    }

    @FXML
    public void handleSignUp(ActionEvent event) {
        NavigationManager.loadScene("/fxml/SignupPage.fxml", "CampusFlow - Create Account", 880, 720);
    }

    @FXML
    public void handleTogglePassword(ActionEvent event) {
        isPasswordVisible = !isPasswordVisible;
        if (isPasswordVisible) {
            passwordTextField.setText(passwordField.getText());
            passwordTextField.setVisible(true);
            passwordTextField.setManaged(true);
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            togglePasswordButton.setText("🔒");
        } else {
            passwordField.setText(passwordTextField.getText());
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            passwordTextField.setVisible(false);
            passwordTextField.setManaged(false);
            togglePasswordButton.setText("👁");
        }
    }

    @FXML
    public void handleForgotPassword(ActionEvent event) {
        NavigationManager.loadScene("/fxml/ForgotPasswordPage.fxml", "CampusFlow - Reset Password", 880, 720);
    }

    /**
     * TOPIC 13: Event Handler for Login Action
     */
    @FXML
    public void handleLogin(ActionEvent event) {
        String rawUsername = usernameField.getText().trim();
        while (rawUsername.toLowerCase().contains("@thapar.edu@thapar.edu")) {
            rawUsername = rawUsername.replaceFirst("(?i)@thapar\\.edu@thapar\\.edu", "@thapar.edu");
            usernameField.setText(rawUsername);
        }
        final String username = rawUsername;
        String password = isPasswordVisible ? passwordTextField.getText().trim() : passwordField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please enter both username and password.");
            return;
        }

        statusLabel.setText("Authenticating with Spring Boot backend...");
        loginButton.setDisable(true);
        if (loadingSpinner != null) loadingSpinner.setVisible(true);

        Task<Boolean> loginTask = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return ApiClient.getInstance().login(username, password);
            }
        };

        loginTask.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            NavigationManager.showDashboardByRole();
        });

        loginTask.setOnFailed(e -> {
            loginButton.setDisable(false);
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            Throwable ex = loginTask.getException();
            String msg = ex != null ? ex.getMessage() : "Authentication failed.";
            if (msg.contains("Connection refused") || msg.contains("connect")) {
                statusLabel.setText("Backend server not running! Please start the Spring Boot backend on port 8080.");
            } else {
                statusLabel.setText(msg);
            }
        });

        new Thread(loginTask).start();
    }
}
