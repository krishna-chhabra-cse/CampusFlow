package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.BookingItem;
import com.campus.client.model.ResourceItem;
import com.campus.client.util.DialogUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Controller for BookingForm modal.
 * Demonstrates Topic 13: Event-Driven Programming with transactional conflict verification.
 */
public class BookingFormController {

    @FXML private Label resourceNameLabel;
    @FXML private Label resourceDetailsLabel;
    @FXML private TextField purposeField;
    @FXML private DatePicker bookingDatePicker;
    @FXML private TextField attendeesField;
    @FXML private ComboBox<String> startComboBox;
    @FXML private ComboBox<String> endComboBox;
    @FXML private Label approvalNoticeLabel;
    @FXML private Button submitButton;

    private ResourceItem selectedResource;
    private Stage dialogStage;

    public void setDialogStage(Stage dialogStage) {
        this.dialogStage = dialogStage;
    }

    public void setInitialData(ResourceItem resource, LocalDate date, String startTime, String endTime) {
        this.selectedResource = resource;
        resourceNameLabel.setText(resource.getName());
        resourceDetailsLabel.setText(String.format("Type: %s | Location: %s | Max Capacity: %d",
                resource.getType(), resource.getLocation(), resource.getCapacity()));

        purposeField.setText("Academic Workshop Session");
        bookingDatePicker.setValue(date != null ? date : LocalDate.now().plusDays(1));
        attendeesField.setText(String.valueOf(Math.min(25, resource.getCapacity())));

        var times = FXCollections.observableArrayList(
                "08:00", "09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00", "20:00"
        );
        startComboBox.setItems(times);
        endComboBox.setItems(times);

        startComboBox.setValue(startTime != null ? startTime : "09:00");
        endComboBox.setValue(endTime != null ? endTime : "11:00");

        if (!resource.isRequiresApproval()) {
            approvalNoticeLabel.setText("✓ Instant Confirmation: This resource does not require manual approver review.");
            approvalNoticeLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 11px;");
        }
    }

    @FXML
    public void handleSubmit(ActionEvent event) {
        String purpose = purposeField.getText().trim();
        LocalDate date = bookingDatePicker.getValue();
        String startStr = startComboBox.getValue();
        String endStr = endComboBox.getValue();

        if (purpose.isEmpty() || date == null || startStr == null || endStr == null) {
            DialogUtil.showError("Validation Error", "Please fill in all booking fields.");
            return;
        }

        int attendees;
        try {
            attendees = Integer.parseInt(attendeesField.getText().trim());
        } catch (NumberFormatException e) {
            DialogUtil.showError("Validation Error", "Attendees count must be a valid positive number.");
            return;
        }

        LocalTime startTime = LocalTime.parse(startStr);
        LocalTime endTime = LocalTime.parse(endStr);
        LocalDateTime startDt = LocalDateTime.of(date, startTime);
        LocalDateTime endDt = LocalDateTime.of(date, endTime);

        submitButton.setDisable(true);

        Task<BookingItem> bookingTask = new Task<>() {
            @Override
            protected BookingItem call() throws Exception {
                return ApiClient.getInstance().createBooking(
                        selectedResource.getId(),
                        purpose,
                        startDt.toString(),
                        endDt.toString(),
                        attendees
                );
            }
        };

        bookingTask.setOnSucceeded(e -> {
            submitButton.setDisable(false);
            BookingItem result = bookingTask.getValue();
            DialogUtil.showInfo("Booking Successful",
                    "Reservation code: " + result.getBookingCode() + "\nStatus: " + result.getStatus() +
                    (result.getStatus().equals("CONFIRMED") ?
                            "\nYour slot is immediately confirmed!" :
                            "\nRequest routed for supervisor approval. SLA countdown started."));
            if (dialogStage != null) {
                dialogStage.close();
            }
        });

        bookingTask.setOnFailed(e -> {
            submitButton.setDisable(false);
            Throwable ex = bookingTask.getException();
            DialogUtil.showError("Reservation Conflict or Error",
                    ex != null ? ex.getMessage() : "Failed to record booking.");
        });

        new Thread(bookingTask).start();
    }

    @FXML
    public void handleCancel(ActionEvent event) {
        if (dialogStage != null) {
            dialogStage.close();
        }
    }

    public static void openBookingModal(ResourceItem resource, LocalDate date, String startTime, String endTime) {
        try {
            FXMLLoader loader = new FXMLLoader(BookingFormController.class.getResource("/fxml/BookingForm.fxml"));
            Parent root = loader.load();

            BookingFormController controller = loader.getController();
            Stage stage = new Stage();
            stage.setTitle("Reserve Resource: " + resource.getName());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            controller.setDialogStage(stage);
            controller.setInitialData(resource, date, startTime, endTime);
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            DialogUtil.showError("Error Opening Form", "Could not open booking modal: " + e.getMessage());
        }
    }
}
