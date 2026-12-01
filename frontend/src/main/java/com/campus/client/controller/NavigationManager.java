package com.campus.client.controller;

import com.campus.client.model.UserSession;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class NavigationManager {

    private static Stage primaryStage;
    private static String currentTheme = "LIGHT";

    public static void setPrimaryStage(Stage stage) {
        primaryStage = stage;
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static String getCurrentTheme() {
        return currentTheme;
    }

    public static void applyTheme(String theme) {
        currentTheme = (theme != null && !theme.isBlank()) ? theme.toUpperCase() : "LIGHT";
        if (primaryStage != null && primaryStage.getScene() != null) {
            applyThemeToScene(primaryStage.getScene(), currentTheme);
        }
    }

    public static void applyThemeToScene(Scene scene, String theme) {
        if (scene == null) return;
        try {
            String darkCss = NavigationManager.class.getResource("/css/dark.css").toExternalForm();
            scene.getStylesheets().remove(darkCss);
            if ("DARK".equalsIgnoreCase(theme)) {
                if (!scene.getStylesheets().contains(darkCss)) {
                    scene.getStylesheets().add(darkCss);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void showLogin() {
        loadScene("/fxml/LoginPage.fxml", "CampusFlow - Sign In", 880, 720);
    }

    public static void showDashboardByRole() {
        String role = UserSession.getInstance().getRole();
        if (role == null) {
            showLogin();
            return;
        }

        switch (role.toUpperCase()) {
            case "STUDENT" -> loadScene("/fxml/StudentDashboard.fxml", "CampusFlow - Student Portal", 1200, 800);
            case "FACULTY" -> loadScene("/fxml/FacultyDashboard.fxml", "CampusFlow - Faculty Workspace", 1200, 800);
            case "HOD" -> loadScene("/fxml/HODDashboard.fxml", "CampusFlow - HOD Executive Desk", 1200, 800);
            case "ADMIN" -> loadScene("/fxml/AdminDashboard.fxml", "CampusFlow - Administrative Console", 1240, 820);
            default -> showLogin();
        }
    }

    public static void loadScene(String fxmlPath, String title, double width, double height) {
        try {
            FXMLLoader loader = new FXMLLoader(NavigationManager.class.getResource(fxmlPath));
            Parent root = loader.load();
            Scene scene = new Scene(root, width, height);
            scene.getStylesheets().add(NavigationManager.class.getResource("/css/style.css").toExternalForm());
            applyThemeToScene(scene, currentTheme);

            primaryStage.setTitle(title);
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to load view: " + fxmlPath + " (" + e.getMessage() + ")", e);
        }
    }
}
