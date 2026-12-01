package com.campus.client;

import com.campus.client.controller.NavigationManager;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Main JavaFX Application Entry Point.
 * Demonstrates Topic 12 & 13: JavaFX Desktop Client Architecture & Event-Driven UI.
 */
public class CampusApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        NavigationManager.setPrimaryStage(primaryStage);
        NavigationManager.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
