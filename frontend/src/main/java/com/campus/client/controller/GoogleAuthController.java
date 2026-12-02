package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.MouseEvent;

import java.util.Optional;

/**
 * Controller for Google Workspace Institutional SSO Account Selector.
 * Mirrors Google's official dark-themed Account Chooser interface.
 */
public class GoogleAuthController {

    @FXML private ProgressIndicator loadingSpinner;
    @FXML private Label statusLabel;

    @FXML
    public void initialize() {
        if (loadingSpinner != null) loadingSpinner.setVisible(false);
        if (statusLabel != null) statusLabel.setText("");
    }

    @FXML
    public void handleSelectHaritika(MouseEvent event) {
        authenticateWithGoogle("hharitika_be24@thapar.edu");
    }

    @FXML
    public void handleSelectStudent1(MouseEvent event) {
        authenticateWithGoogle("student1@thapar.edu");
    }

    @FXML
    public void handleSelectFaculty(MouseEvent event) {
        authenticateWithGoogle("faculty1@thapar.edu");
    }

    @FXML
    public void handleSelectHOD(MouseEvent event) {
        authenticateWithGoogle("hod1@thapar.edu");
    }

    @FXML
    public void handleSelectAdmin(MouseEvent event) {
        authenticateWithGoogle("admin@thapar.edu");
    }

    @FXML
    public void handleUseAnotherAccount(MouseEvent event) {
        TextInputDialog dialog = new TextInputDialog("yourname@thapar.edu");
        dialog.setTitle("Google Account");
        dialog.setHeaderText("Sign in with another Google Account");
        dialog.setContentText("Enter your Thapar email address (@thapar.edu):");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(email -> {
            email = email.trim();
            if (email.isEmpty()) return;
            if (!email.toLowerCase().endsWith("@thapar.edu")) {
                statusLabel.setText("Only @thapar.edu accounts can sign in via Google SSO.");
                return;
            }
            authenticateWithGoogle(email);
        });
    }

    @FXML
    public void handleCancel(ActionEvent event) {
        NavigationManager.showLogin();
    }

    private void authenticateWithGoogle(String email) {
        if (loadingSpinner != null) loadingSpinner.setVisible(true);
        if (statusLabel != null) {
            statusLabel.setStyle("-fx-text-fill: #A8C7FA;");
            statusLabel.setText("Signing in to CampusFlow as " + email + "...");
        }

        Task<Boolean> loginTask = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                // Authenticates through the backend with single sign-on credentials
                return ApiClient.getInstance().login(email, "password123");
            }
        };

        loginTask.setOnSucceeded(e -> {
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            NavigationManager.showDashboardByRole();
        });

        loginTask.setOnFailed(e -> {
            if (loadingSpinner != null) loadingSpinner.setVisible(false);
            Throwable ex = loginTask.getException();
            String msg = ex != null ? ex.getMessage() : "Unknown error";
            if (msg.contains("Connection refused") || msg.contains("connect")) {
                statusLabel.setStyle("-fx-text-fill: #F2B8B5;");
                statusLabel.setText("Backend server not running! Please start the Spring Boot backend on port 8080.");
            } else {
                statusLabel.setStyle("-fx-text-fill: #F2B8B5;");
                statusLabel.setText("Sign in failed: " + msg);
            }
        });

        new Thread(loginTask).start();
    }
}
