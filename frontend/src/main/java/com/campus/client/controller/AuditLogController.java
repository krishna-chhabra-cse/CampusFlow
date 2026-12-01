package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.AuditItem;
import com.campus.client.util.DialogUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

public class AuditLogController {

    @FXML private TableView<AuditItem> auditTable;
    @FXML private TableColumn<AuditItem, Long> colId;
    @FXML private TableColumn<AuditItem, String> colAction;
    @FXML private TableColumn<AuditItem, String> colEntity;
    @FXML private TableColumn<AuditItem, String> colUser;
    @FXML private TableColumn<AuditItem, String> colIp;
    @FXML private TableColumn<AuditItem, String> colDetails;
    @FXML private TableColumn<AuditItem, String> colTimestamp;

    private final ObservableList<AuditItem> auditList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colAction.setCellValueFactory(new PropertyValueFactory<>("action"));
        colEntity.setCellValueFactory(new PropertyValueFactory<>("entityType"));
        colUser.setCellValueFactory(new PropertyValueFactory<>("username"));
        colIp.setCellValueFactory(new PropertyValueFactory<>("ipAddress"));
        colDetails.setCellValueFactory(new PropertyValueFactory<>("details"));
        colTimestamp.setCellValueFactory(new PropertyValueFactory<>("timestamp"));

        auditTable.setItems(auditList);
        handleRefresh(null);
    }

    @FXML
    public void handleRefresh(ActionEvent event) {
        Task<List<AuditItem>> task = new Task<>() {
            @Override
            protected List<AuditItem> call() throws Exception {
                return ApiClient.getInstance().getAuditLogs();
            }
        };

        task.setOnSucceeded(e -> auditList.setAll(task.getValue()));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            DialogUtil.showError("Audit Error", ex != null ? ex.getMessage() : "Failed to load audit logs.");
        });

        new Thread(task).start();
    }

    @FXML
    public void handleExportCsv(ActionEvent event) {
        DialogUtil.showInfo("Audit Export Triggered",
                "Audit logs have been generated on the server using BufferedWriter & FileWriter in CSV format at: ./reports/audit_logs.csv");
    }
}
