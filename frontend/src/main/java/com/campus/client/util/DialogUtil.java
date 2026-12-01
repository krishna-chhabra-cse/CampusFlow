package com.campus.client.util;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Modern SaaS UI Dialog System for CampusFlow.
 * Replaces outdated Windows/browser alerts with custom-styled, crimson/blush themed modal windows.
 */
public class DialogUtil {

    private static final String CSS_PATH = "/css/style.css";

    public static void showInfo(String title, String message) {
        showCustomDialog("✓", title, message, "#059669", "#ECFDF5", "Continue", null);
    }

    public static void showError(String title, String message) {
        showCustomDialog("✕", title, message, "#B91C1C", "#FFF1F2", "Understood", null);
    }

    public static boolean showConfirmation(String title, String message) {
        AtomicBoolean confirmed = new AtomicBoolean(false);
        showCustomDialog("?", title, message, "#B91C1C", "#FFF1F2", "Confirm Action", () -> confirmed.set(true));
        return confirmed.get();
    }

    public static Optional<String> showTextInput(String title, String header, String placeholder) {
        AtomicReference<String> result = new AtomicReference<>(null);

        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initStyle(StageStyle.UTILITY);
        stage.setTitle(title);

        VBox root = new VBox(16.0);
        root.setPadding(new Insets(24.0, 28.0, 24.0, 28.0));
        root.setStyle("-fx-background-color: #FFFFFF; -fx-font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;");

        HBox headerBox = new HBox(12.0);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        Label iconBadge = new Label("✎");
        iconBadge.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #B91C1C; -fx-background-color: #FFF1F2; -fx-background-radius: 10px; -fx-padding: 8px 12px;");

        VBox titleBox = new VBox(2.0);
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #0F172A;");
        Label headerLbl = new Label(header);
        headerLbl.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #64748B;");
        titleBox.getChildren().addAll(titleLbl, headerLbl);
        headerBox.getChildren().addAll(iconBadge, titleBox);

        TextField inputField = new TextField();
        inputField.setPromptText(placeholder);
        inputField.setPrefHeight(40.0);
        inputField.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #CBD5E1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 8px 12px; -fx-font-size: 13px; -fx-text-fill: #0F172A;");

        HBox btnBox = new HBox(10.0);
        btnBox.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #475569; -fx-font-weight: 600; -fx-font-size: 12.5px; -fx-background-radius: 8px; -fx-padding: 8px 18px; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> stage.close());

        Button confirmBtn = new Button("Submit");
        confirmBtn.setStyle("-fx-background-color: #B91C1C; -fx-text-fill: #FFFFFF; -fx-font-weight: 700; -fx-font-size: 12.5px; -fx-background-radius: 8px; -fx-padding: 8px 20px; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(185, 28, 28, 0.25), 6, 0, 0, 2);");
        confirmBtn.setOnAction(e -> {
            String txt = inputField.getText().trim();
            if (!txt.isEmpty()) {
                result.set(txt);
                stage.close();
            }
        });

        btnBox.getChildren().addAll(cancelBtn, confirmBtn);
        root.getChildren().addAll(headerBox, inputField, btnBox);

        Scene scene = new Scene(root, 440, 210);
        try {
            scene.getStylesheets().add(DialogUtil.class.getResource(CSS_PATH).toExternalForm());
        } catch (Exception ignored) {}
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.showAndWait();

        return Optional.ofNullable(result.get());
    }

    private static void showCustomDialog(String symbol, String title, String message,
                                         String iconColor, String iconBg, String primaryBtnText,
                                         Runnable onConfirm) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initStyle(StageStyle.UTILITY);
        stage.setTitle(title);

        VBox root = new VBox(18.0);
        root.setPadding(new Insets(24.0, 28.0, 24.0, 28.0));
        root.setStyle("-fx-background-color: #FFFFFF; -fx-font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;");

        HBox topBox = new HBox(14.0);
        topBox.setAlignment(Pos.TOP_LEFT);

        Label iconLbl = new Label(symbol);
        iconLbl.setStyle(String.format(
                "-fx-font-size: 18px; -fx-font-weight: 900; -fx-text-fill: %s; -fx-background-color: %s; -fx-background-radius: 12px; -fx-padding: 10px 16px; -fx-alignment: center;",
                iconColor, iconBg));

        VBox textBox = new VBox(6.0);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #0F172A; -fx-letter-spacing: -0.3px;");
        titleLbl.setWrapText(true);

        Label msgLbl = new Label(message);
        msgLbl.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569; -fx-line-spacing: 2px;");
        msgLbl.setWrapText(true);
        msgLbl.setMaxWidth(380.0);

        textBox.getChildren().addAll(titleLbl, msgLbl);
        topBox.getChildren().addAll(iconLbl, textBox);

        HBox actionsBox = new HBox(10.0);
        actionsBox.setAlignment(Pos.CENTER_RIGHT);

        if (onConfirm != null) {
            Button cancelBtn = new Button("Cancel");
            cancelBtn.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-text-fill: #475569; -fx-font-weight: 600; -fx-font-size: 12.5px; -fx-background-radius: 8px; -fx-border-radius: 8px; -fx-padding: 8px 18px; -fx-cursor: hand;");
            cancelBtn.setOnAction(e -> stage.close());
            actionsBox.getChildren().add(cancelBtn);
        }

        Button primaryBtn = new Button(primaryBtnText);
        primaryBtn.setStyle("-fx-background-color: #B91C1C; -fx-text-fill: #FFFFFF; -fx-font-weight: 700; -fx-font-size: 12.5px; -fx-background-radius: 8px; -fx-padding: 8px 22px; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(185, 28, 28, 0.28), 6, 0, 0, 2);");
        primaryBtn.setOnAction(e -> {
            stage.close();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });

        actionsBox.getChildren().add(primaryBtn);

        root.getChildren().addAll(topBox, actionsBox);

        Scene scene = new Scene(root, 480, 210);
        try {
            scene.getStylesheets().add(DialogUtil.class.getResource(CSS_PATH).toExternalForm());
        } catch (Exception ignored) {}
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.showAndWait();
    }
}
