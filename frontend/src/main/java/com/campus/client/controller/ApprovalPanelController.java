package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.ApprovalItem;
import com.campus.client.util.DialogUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

/**
 * Controller for ApprovalPanel.
 * Demonstrates Topic 13: Real Event-Driven Approver Workflows.
 */
public class ApprovalPanelController {

    @FXML private TableView<ApprovalItem> taskTable;
    @FXML private TableColumn<ApprovalItem, Long> colId;
    @FXML private TableColumn<ApprovalItem, String> colResource;
    @FXML private TableColumn<ApprovalItem, String> colRequester;
    @FXML private TableColumn<ApprovalItem, String> colPurpose;
    @FXML private TableColumn<ApprovalItem, String> colSlot;
    @FXML private TableColumn<ApprovalItem, String> colDeadline;
    @FXML private TableColumn<ApprovalItem, Boolean> colEscalated;

    @FXML private TextField commentsField;
    @FXML private Button approveButton;
    @FXML private Button rejectButton;

    private final ObservableList<ApprovalItem> taskList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colResource.setCellValueFactory(new PropertyValueFactory<>("resourceName"));
        colRequester.setCellValueFactory(new PropertyValueFactory<>("requesterName"));
        colPurpose.setCellValueFactory(new PropertyValueFactory<>("purpose"));
        colSlot.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        colDeadline.setCellValueFactory(new PropertyValueFactory<>("deadline"));
        colEscalated.setCellValueFactory(new PropertyValueFactory<>("escalated"));

        taskTable.setItems(taskList);

        // TOPIC 13: Selection listener enables Approve/Reject buttons
        taskTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasSelection = (newVal != null);
            approveButton.setDisable(!hasSelection);
            rejectButton.setDisable(!hasSelection);
        });

        handleRefresh(null);
    }

    @FXML
    public void handleRefresh(ActionEvent event) {
        Task<List<ApprovalItem>> fetchTask = new Task<>() {
            @Override
            protected List<ApprovalItem> call() throws Exception {
                return ApiClient.getInstance().getPendingApprovals();
            }
        };

        fetchTask.setOnSucceeded(e -> taskList.setAll(fetchTask.getValue()));
        fetchTask.setOnFailed(e -> {
            Throwable ex = fetchTask.getException();
            DialogUtil.showError("Error Loading Approvals", ex != null ? ex.getMessage() : "Failed to load tasks.");
        });

        new Thread(fetchTask).start();
    }

    /**
     * TOPIC 13: Approve button processes approval and confirms booking
     */
    @FXML
    public void handleApprove(ActionEvent event) {
        processDecision(true);
    }

    /**
     * TOPIC 13: Reject button processes rejection
     */
    @FXML
    public void handleReject(ActionEvent event) {
        processDecision(false);
    }

    private void processDecision(boolean approve) {
        ApprovalItem selected = taskTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        String actionName = approve ? "APPROVE" : "REJECT";
        boolean confirmed = DialogUtil.showConfirmation("Confirm " + actionName,
                "Are you sure you want to " + actionName + " reservation for " + selected.getResourceName() + "?");
        if (!confirmed) return;

        String comments = commentsField.getText().trim();

        Task<Void> decisionTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                ApiClient.getInstance().processApproval(selected.getId(), approve, comments);
                return null;
            }
        };

        decisionTask.setOnSucceeded(e -> {
            DialogUtil.showInfo("Decision Recorded",
                    "The booking request has been " + (approve ? "CONFIRMED" : "REJECTED") + " successfully.");
            commentsField.clear();
            handleRefresh(null);
        });

        decisionTask.setOnFailed(e -> {
            Throwable ex = decisionTask.getException();
            DialogUtil.showError("Action Failed", ex != null ? ex.getMessage() : "Unable to process decision.");
        });

        new Thread(decisionTask).start();
    }
}
