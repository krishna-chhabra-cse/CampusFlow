package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.BookingItem;
import com.campus.client.model.UserSession;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.List;

public class HODDashboardController {

    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private Button btnAnalytics;
    @FXML private Button btnEscalations;
    @FXML private Button btnAllBookings;
    @FXML private Button btnAudit;

    @FXML private StackPane contentArea;
    @FXML private VBox allBookingsView;
    private Parent analyticsView;
    private Parent escalationsView;
    private Parent auditView;

    @FXML private TableView<BookingItem> allBookingsTable;
    @FXML private TableColumn<BookingItem, String> colCode;
    @FXML private TableColumn<BookingItem, String> colResource;
    @FXML private TableColumn<BookingItem, String> colUser;
    @FXML private TableColumn<BookingItem, String> colPurpose;
    @FXML private TableColumn<BookingItem, String> colSlot;
    @FXML private TableColumn<BookingItem, Integer> colAttendees;
    @FXML private TableColumn<BookingItem, String> colStatus;

    private final ObservableList<BookingItem> allBookingsList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        UserSession session = UserSession.getInstance();
        userNameLabel.setText(session.getFullName() != null ? session.getFullName() : session.getUsername());
        userRoleLabel.setText("HOD | " + (session.getDepartment() != null ? session.getDepartment() : "General"));

        colCode.setCellValueFactory(new PropertyValueFactory<>("bookingCode"));
        colResource.setCellValueFactory(new PropertyValueFactory<>("resourceName"));
        colUser.setCellValueFactory(new PropertyValueFactory<>("userName"));
        colPurpose.setCellValueFactory(new PropertyValueFactory<>("purpose"));
        colSlot.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        colAttendees.setCellValueFactory(new PropertyValueFactory<>("attendeesCount"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        allBookingsTable.setItems(allBookingsList);

        try {
            FXMLLoader analyticsLoader = new FXMLLoader(getClass().getResource("/fxml/AnalyticsDashboard.fxml"));
            analyticsView = analyticsLoader.load();
            contentArea.getChildren().add(analyticsView);

            FXMLLoader escLoader = new FXMLLoader(getClass().getResource("/fxml/ApprovalPanel.fxml"));
            escalationsView = escLoader.load();
            contentArea.getChildren().add(escalationsView);

            FXMLLoader auditLoader = new FXMLLoader(getClass().getResource("/fxml/AuditLog.fxml"));
            auditView = auditLoader.load();
            contentArea.getChildren().add(auditView);
        } catch (IOException e) {
            e.printStackTrace();
        }

        showAnalyticsTab(null);
    }

    @FXML
    public void showAnalyticsTab(ActionEvent event) {
        setAllViewsHidden();
        if (analyticsView != null) analyticsView.setVisible(true);
        setActiveButton(btnAnalytics);
    }

    @FXML
    public void showEscalationsTab(ActionEvent event) {
        setAllViewsHidden();
        if (escalationsView != null) escalationsView.setVisible(true);
        setActiveButton(btnEscalations);
    }

    @FXML
    public void showAllBookingsTab(ActionEvent event) {
        setAllViewsHidden();
        allBookingsView.setVisible(true);
        setActiveButton(btnAllBookings);
        refreshAllBookings(null);
    }

    @FXML
    public void showAuditTab(ActionEvent event) {
        setAllViewsHidden();
        if (auditView != null) auditView.setVisible(true);
        setActiveButton(btnAudit);
    }

    private void setAllViewsHidden() {
        if (analyticsView != null) analyticsView.setVisible(false);
        if (escalationsView != null) escalationsView.setVisible(false);
        if (allBookingsView != null) allBookingsView.setVisible(false);
        if (auditView != null) auditView.setVisible(false);
    }

    private void setActiveButton(Button active) {
        btnAnalytics.getStyleClass().remove("nav-button-active");
        btnEscalations.getStyleClass().remove("nav-button-active");
        btnAllBookings.getStyleClass().remove("nav-button-active");
        btnAudit.getStyleClass().remove("nav-button-active");
        if (active != null) active.getStyleClass().add("nav-button-active");
    }

    @FXML
    public void refreshAllBookings(ActionEvent event) {
        Task<List<BookingItem>> task = new Task<>() {
            @Override
            protected List<BookingItem> call() throws Exception {
                return ApiClient.getInstance().getAllBookings();
            }
        };
        task.setOnSucceeded(e -> allBookingsList.setAll(task.getValue()));
        new Thread(task).start();
    }

    @FXML
    public void handleLogout(ActionEvent event) {
        UserSession.getInstance().clear();
        NavigationManager.showLogin();
    }
}
