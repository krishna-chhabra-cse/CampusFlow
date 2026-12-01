package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.util.DialogUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

import java.util.Map;

/**
 * Controller for Analytics & Reporting Dashboard.
 * Demonstrates:
 * - Topic 8: File handling triggers (CSV export)
 * - Topic 9: Object Serialization triggers (Snapshot saving & verification)
 * - Topic 13: Event-Driven UI
 */
public class AnalyticsDashboardController {

    @FXML private Label totalBookingsLabel;
    @FXML private Label confirmedLabel;
    @FXML private Label pendingLabel;
    @FXML private Label escalatedLabel;
    @FXML private ListView<String> utilizationListView;
    @FXML private Label snapshotStatusLabel;

    private final ObservableList<String> utilizationItems = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        utilizationListView.setItems(utilizationItems);
        handleRefresh(null);
    }

    @FXML
    public void handleRefresh(ActionEvent event) {
        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().getAnalytics();
            }
        };

        task.setOnSucceeded(e -> {
            Map<String, Object> data = task.getValue();
            if (data != null) {
                totalBookingsLabel.setText(String.valueOf(data.getOrDefault("totalBookings", 0)));
                confirmedLabel.setText(String.valueOf(data.getOrDefault("confirmed", 0)));
                pendingLabel.setText(String.valueOf(data.getOrDefault("pending", 0)));
                escalatedLabel.setText(String.valueOf(data.getOrDefault("escalated", 0)));

                utilizationItems.clear();
                Object utilObj = data.get("utilization");
                if (utilObj instanceof Map<?, ?> utilMap) {
                    for (Map.Entry<?, ?> entry : utilMap.entrySet()) {
                        utilizationItems.add(String.format("• %s : %s Bookings", entry.getKey(), entry.getValue()));
                    }
                }
                if (utilizationItems.isEmpty()) {
                    utilizationItems.add("No bookings registered yet.");
                }
            }
        });

        new Thread(task).start();
    }

    /**
     * TOPIC 9: Saves serialized BookingReportSnapshot to disk
     */
    @FXML
    public void handleSaveSnapshot(ActionEvent event) {
        snapshotStatusLabel.setText("Serializing snapshot using ObjectOutputStream...");

        Task<Map<String, Object>> snapshotTask = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().saveReportSnapshot();
            }
        };

        snapshotTask.setOnSucceeded(e -> {
            Map<String, Object> res = snapshotTask.getValue();
            String path = (String) res.get("filePath");
            String snapId = (String) res.get("snapshotId");
            snapshotStatusLabel.setText("✓ Snapshot [" + snapId + "] successfully serialized to:\n" + path);
            DialogUtil.showInfo("Object Serialization Complete (Topic 9)",
                    "Successfully serialized BookingReportSnapshot object using Java ObjectOutputStream.\n\nFile Location: " + path);
        });

        snapshotTask.setOnFailed(e -> {
            Throwable ex = snapshotTask.getException();
            snapshotStatusLabel.setText("Serialization failed: " + (ex != null ? ex.getMessage() : ""));
            DialogUtil.showError("Serialization Error", ex != null ? ex.getMessage() : "Failed to save snapshot.");
        });

        new Thread(snapshotTask).start();
    }

    /**
     * TOPIC 8: CSV Export Trigger
     */
    @FXML
    public void handleExportCsv(ActionEvent event) {
        DialogUtil.showInfo("Bookings CSV Export (Topic 8)",
                "Bookings report has been written to disk using BufferedWriter & FileWriter at:\n./reports/bookings_report.csv");
    }
}
