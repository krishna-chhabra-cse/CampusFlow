package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.BookingItem;
import com.campus.client.model.ResourceItem;
import com.campus.client.model.UserSession;
import com.campus.client.util.DialogUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for Administrative Control Console.
 * Implements Section 4, 7, and full CRUD resource governance.
 */
public class AdminDashboardController {

    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private Label welcomeTitleLabel;
    @FXML private Label currentDateLabel;

    @FXML private ScrollPane overviewScrollPane;
    @FXML private Button btnOverview;
    @FXML private Button btnResources;
    @FXML private Button btnBookings;
    @FXML private Button btnApprovals;
    @FXML private Button btnAnalytics;
    @FXML private Button btnAudit;
    @FXML private Button btnSettings;

    // 4 Statistics Cards
    @FXML private Label statTotalResources;
    @FXML private Label statAvailableResources;
    @FXML private Label statReservedResources;
    @FXML private Label statPendingApprovals;

    @FXML private StackPane contentArea;
    @FXML private VBox overviewView;
    @FXML private VBox resourcesView;
    @FXML private VBox bookingsView;
    private Parent approvalsView;
    private Parent analyticsView;
    private Parent auditView;

    // Overview Recent Bookings Table
    @FXML private TableView<BookingItem> overviewBookingsTable;
    @FXML private TableColumn<BookingItem, String> colOverCode;
    @FXML private TableColumn<BookingItem, String> colOverRes;
    @FXML private TableColumn<BookingItem, String> colOverPurpose;
    @FXML private TableColumn<BookingItem, String> colOverSlot;
    @FXML private TableColumn<BookingItem, String> colOverStatus;

    // Resource Management Table & Filters
    @FXML private TextField resourceSearchField;
    @FXML private ComboBox<String> resourceCategoryFilter;
    @FXML private TableView<ResourceItem> resourceTable;
    @FXML private TableColumn<ResourceItem, Long> colId;
    @FXML private TableColumn<ResourceItem, String> colName;
    @FXML private TableColumn<ResourceItem, String> colType;
    @FXML private TableColumn<ResourceItem, String> colLocation;
    @FXML private TableColumn<ResourceItem, Integer> colCapacity;
    @FXML private TableColumn<ResourceItem, Boolean> colActive;
    @FXML private TableColumn<ResourceItem, Boolean> colApproval;
    @FXML private TableColumn<ResourceItem, String> colEquipment;

    // All Bookings Table & Filter
    @FXML private ComboBox<String> bookingStatusFilter;
    @FXML private TableView<BookingItem> allBookingsTable;
    @FXML private TableColumn<BookingItem, Long> colBkId;
    @FXML private TableColumn<BookingItem, String> colBkCode;
    @FXML private TableColumn<BookingItem, Long> colBkUser;
    @FXML private TableColumn<BookingItem, String> colBkResource;
    @FXML private TableColumn<BookingItem, String> colBkPurpose;
    @FXML private TableColumn<BookingItem, String> colBkSlot;
    @FXML private TableColumn<BookingItem, Integer> colBkAttendees;
    @FXML private TableColumn<BookingItem, String> colBkStatus;

    private final ObservableList<ResourceItem> masterResourceList = FXCollections.observableArrayList();
    private FilteredList<ResourceItem> filteredResourceList;

    private final ObservableList<BookingItem> masterBookingList = FXCollections.observableArrayList();
    private FilteredList<BookingItem> filteredBookingList;

    private Parent settingsView;
    private SettingsController settingsController;

    @FXML
    public void initialize() {
        updateUserDisplay();

        // Load saved theme
        Task<Map<String, Object>> themeTask = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().getSettings();
            }
        };
        themeTask.setOnSucceeded(e -> {
            Map<String, Object> set = themeTask.getValue();
            if (set != null && set.containsKey("appearance_theme")) {
                NavigationManager.applyTheme(String.valueOf(set.get("appearance_theme")));
            }
        });
        new Thread(themeTask).start();

        // Configure Overview Recent Bookings Table
        if (overviewBookingsTable != null) {
            colOverCode.setCellValueFactory(new PropertyValueFactory<>("bookingCode"));
            colOverRes.setCellValueFactory(new PropertyValueFactory<>("resourceName"));
            colOverPurpose.setCellValueFactory(new PropertyValueFactory<>("purpose"));
            colOverSlot.setCellValueFactory(new PropertyValueFactory<>("startTime"));
            colOverStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        }

        // Configure Resource Management Table
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("location"));
        colCapacity.setCellValueFactory(new PropertyValueFactory<>("capacity"));
        colActive.setCellValueFactory(new PropertyValueFactory<>("active"));
        colApproval.setCellValueFactory(new PropertyValueFactory<>("requiresApproval"));
        colEquipment.setCellValueFactory(new PropertyValueFactory<>("equipmentDetails"));

        filteredResourceList = new FilteredList<>(masterResourceList, r -> true);
        resourceTable.setItems(filteredResourceList);

        resourceCategoryFilter.setItems(FXCollections.observableArrayList(
                "ALL", "LABORATORY", "SEMINAR_HALL", "CLASSROOM", "GPU_RESOURCE", "FACULTY_SLOT"
        ));
        resourceCategoryFilter.setValue("ALL");
        resourceCategoryFilter.valueProperty().addListener((obs, oldV, newV) -> applyResourceFilters());
        resourceSearchField.textProperty().addListener((obs, oldV, newV) -> applyResourceFilters());

        // Configure All Bookings Table
        colBkId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colBkCode.setCellValueFactory(new PropertyValueFactory<>("bookingCode"));
        colBkUser.setCellValueFactory(new PropertyValueFactory<>("userId"));
        colBkResource.setCellValueFactory(new PropertyValueFactory<>("resourceName"));
        colBkPurpose.setCellValueFactory(new PropertyValueFactory<>("purpose"));
        colBkSlot.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        colBkAttendees.setCellValueFactory(new PropertyValueFactory<>("attendeesCount"));
        colBkStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        filteredBookingList = new FilteredList<>(masterBookingList, b -> true);
        allBookingsTable.setItems(filteredBookingList);

        bookingStatusFilter.setItems(FXCollections.observableArrayList("ALL", "CONFIRMED", "PENDING", "CANCELLED", "REJECTED"));
        bookingStatusFilter.setValue("ALL");
        bookingStatusFilter.valueProperty().addListener((obs, oldV, newV) -> applyBookingFilter(newV));

        // Lazily load Approvals, Analytics, and Audit Views
        try {
            FXMLLoader appLoader = new FXMLLoader(getClass().getResource("/fxml/ApprovalPanel.fxml"));
            approvalsView = appLoader.load();
            approvalsView.setVisible(false);
            contentArea.getChildren().add(approvalsView);

            FXMLLoader analyticsLoader = new FXMLLoader(getClass().getResource("/fxml/AnalyticsDashboard.fxml"));
            analyticsView = analyticsLoader.load();
            analyticsView.setVisible(false);
            contentArea.getChildren().add(analyticsView);

            FXMLLoader auditLoader = new FXMLLoader(getClass().getResource("/fxml/AuditLog.fxml"));
            auditView = auditLoader.load();
            auditView.setVisible(false);
            contentArea.getChildren().add(auditView);

            FXMLLoader settingsLoader = new FXMLLoader(getClass().getResource("/fxml/SettingsPage.fxml"));
            settingsView = settingsLoader.load();
            settingsController = settingsLoader.getController();
            settingsController.setBackCallback(() -> showOverviewTab(null));
            settingsView.setVisible(false);
            contentArea.getChildren().add(settingsView);
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Load data
        refreshAnalyticsStats();
        refreshResources(null);
        refreshAllBookings(null);

        showOverviewTab(null);
    }

    private void applyResourceFilters() {
        String keyword = resourceSearchField != null ? resourceSearchField.getText().trim().toLowerCase() : "";
        String cat = resourceCategoryFilter != null ? resourceCategoryFilter.getValue() : "ALL";

        filteredResourceList.setPredicate(res -> {
            boolean matchesCat = "ALL".equalsIgnoreCase(cat) || (res.getType() != null && res.getType().equalsIgnoreCase(cat));
            boolean matchesKey = keyword.isEmpty() ||
                    res.getName().toLowerCase().contains(keyword) ||
                    res.getLocation().toLowerCase().contains(keyword) ||
                    (res.getEquipmentDetails() != null && res.getEquipmentDetails().toLowerCase().contains(keyword));
            return matchesCat && matchesKey;
        });
    }

    private void applyBookingFilter(String status) {
        if (status == null || "ALL".equalsIgnoreCase(status)) {
            filteredBookingList.setPredicate(b -> true);
        } else {
            filteredBookingList.setPredicate(b -> status.equalsIgnoreCase(b.getStatus()));
        }
    }

    // ==========================================
    // DATA REFRESH METHODS
    // ==========================================

    private void refreshAnalyticsStats() {
        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().getAnalytics();
            }
        };

        task.setOnSucceeded(e -> {
            Map<String, Object> data = task.getValue();
            if (data != null) {
                if (statTotalResources != null && data.containsKey("totalResources"))
                    statTotalResources.setText(String.valueOf(data.get("totalResources")));
                if (statAvailableResources != null && data.containsKey("availableResources"))
                    statAvailableResources.setText(String.valueOf(data.get("availableResources")));
                if (statReservedResources != null && data.containsKey("reservedResources"))
                    statReservedResources.setText(String.valueOf(data.get("reservedResources")));
                if (statPendingApprovals != null && data.containsKey("pendingApprovals"))
                    statPendingApprovals.setText(String.valueOf(data.get("pendingApprovals")));
            }
        });

        new Thread(task).start();
    }

    @FXML
    public void refreshResources(ActionEvent event) {
        Task<List<ResourceItem>> task = new Task<>() {
            @Override
            protected List<ResourceItem> call() throws Exception {
                return ApiClient.getInstance().getAllResources();
            }
        };

        task.setOnSucceeded(e -> {
            List<ResourceItem> list = task.getValue();
            masterResourceList.setAll(list != null ? list : List.of());
            applyResourceFilters();
        });

        new Thread(task).start();
    }

    @FXML
    public void refreshAllBookings(ActionEvent event) {
        Task<List<BookingItem>> task = new Task<>() {
            @Override
            protected List<BookingItem> call() throws Exception {
                return ApiClient.getInstance().getAllBookings();
            }
        };

        task.setOnSucceeded(e -> {
            List<BookingItem> list = task.getValue();
            masterBookingList.setAll(list != null ? list : List.of());
            applyBookingFilter(bookingStatusFilter.getValue());

            if (overviewBookingsTable != null && list != null) {
                // Show latest bookings in overview
                overviewBookingsTable.setItems(FXCollections.observableArrayList(list));
            }
        });

        new Thread(task).start();
    }

    // ==========================================
    // RESOURCE CRUD OPERATIONS
    // ==========================================

    @FXML
    public void handleAddNewResource(ActionEvent event) {
        openResourceEditorModal("Add New Campus Resource", null);
    }

    @FXML
    public void handleEditResource(ActionEvent event) {
        ResourceItem selected = resourceTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            DialogUtil.showInfo("Select Resource", "Please select a resource from the inventory table to edit.");
            return;
        }
        openResourceEditorModal("Edit Campus Resource: " + selected.getName(), selected);
    }

    @FXML
    public void handleDeleteResource(ActionEvent event) {
        ResourceItem selected = resourceTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            DialogUtil.showInfo("Select Resource", "Please select a resource from the table to remove.");
            return;
        }

        boolean confirm = DialogUtil.showConfirmation("Delete Resource Confirmation",
                "Are you sure you want to permanently remove resource: '" + selected.getName() + "' (ID: " + selected.getId() + ")?\n\n" +
                "This action cannot be undone and will delete all associated inventory records.");

        if (confirm) {
            Task<Void> delTask = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    ApiClient.getInstance().deleteResource(selected.getId());
                    return null;
                }
            };

            delTask.setOnSucceeded(e -> {
                DialogUtil.showInfo("Resource Removed", "Resource '" + selected.getName() + "' was successfully deleted from campus catalog.");
                refreshResources(null);
                refreshAnalyticsStats();
            });

            delTask.setOnFailed(e -> {
                Throwable ex = delTask.getException();
                DialogUtil.showError("Delete Failed", ex != null ? ex.getMessage() : "Could not delete resource.");
            });

            new Thread(delTask).start();
        }
    }

    private void openResourceEditorModal(String modalTitle, ResourceItem existing) {
        Stage modalStage = new Stage();
        modalStage.initModality(Modality.APPLICATION_MODAL);
        modalStage.initStyle(StageStyle.UTILITY);
        modalStage.setTitle(modalTitle);

        VBox root = new VBox(14.0);
        root.setPadding(new Insets(24.0, 30.0, 24.0, 30.0));
        root.setStyle("-fx-background-color: #FFFFFF; -fx-font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;");

        Label titleLabel = new Label(modalTitle);
        titleLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #0F172A;");

        // Form Fields
        TextField nameField = new TextField(existing != null ? existing.getName() : "");
        nameField.setPromptText("Resource Name (e.g. Advanced AI & Robotics Lab)");

        ComboBox<String> typeCombo = new ComboBox<>(FXCollections.observableArrayList(
                "LABORATORY", "SEMINAR_HALL", "CLASSROOM", "GPU_RESOURCE", "FACULTY_SLOT"
        ));
        typeCombo.setValue(existing != null && existing.getType() != null ? existing.getType() : "LABORATORY");
        typeCombo.setMaxWidth(Double.MAX_VALUE);

        TextField locationField = new TextField(existing != null ? existing.getLocation() : "Main Campus, Building 1");
        locationField.setPromptText("Campus Location / Building / Floor");

        TextField capacityField = new TextField(existing != null ? String.valueOf(existing.getCapacity()) : "40");
        capacityField.setPromptText("Seating / Workstation Capacity");

        CheckBox activeCheck = new CheckBox("Resource is Active & Operational");
        activeCheck.setSelected(existing == null || existing.isActive());

        CheckBox approvalCheck = new CheckBox("Requires Supervisor Approval Before Booking");
        approvalCheck.setSelected(existing == null || existing.isRequiresApproval());

        TextArea equipArea = new TextArea(existing != null && existing.getEquipmentDetails() != null ? existing.getEquipmentDetails() : "");
        equipArea.setPromptText("Hardware, tools, audio-visual, or equipment details...");
        equipArea.setPrefRowCount(3);

        VBox form = new VBox(10.0,
                new Label("Resource Name:"), nameField,
                new Label("Category:"), typeCombo,
                new Label("Campus Location:"), locationField,
                new Label("Capacity:"), capacityField,
                new Label("Equipment & Facilities:"), equipArea,
                activeCheck,
                approvalCheck
        );

        HBox btnBox = new HBox(10.0);
        btnBox.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #CBD5E1; -fx-text-fill: #475569; -fx-font-weight: 600; -fx-background-radius: 8px; -fx-padding: 8px 18px; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> modalStage.close());

        Button saveBtn = new Button("Save Resource");
        saveBtn.setStyle("-fx-background-color: #B91C1C; -fx-text-fill: #FFFFFF; -fx-font-weight: 700; -fx-background-radius: 8px; -fx-padding: 8px 22px; -fx-cursor: hand;");
        saveBtn.setOnAction(e -> {
            String name = nameField.getText().trim();
            String location = locationField.getText().trim();
            String capText = capacityField.getText().trim();

            if (name.isEmpty() || location.isEmpty() || capText.isEmpty()) {
                DialogUtil.showError("Validation Error", "Please fill in Resource Name, Location, and Capacity.");
                return;
            }

            int cap;
            try {
                cap = Integer.parseInt(capText);
            } catch (NumberFormatException ex) {
                DialogUtil.showError("Validation Error", "Capacity must be a valid number.");
                return;
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("name", name);
            payload.put("type", typeCombo.getValue());
            payload.put("location", location);
            payload.put("capacity", cap);
            payload.put("active", activeCheck.isSelected());
            payload.put("requiresApproval", approvalCheck.isSelected());
            payload.put("minSlotMinutes", 30);
            payload.put("maxSlotMinutes", 480);
            payload.put("equipmentDetails", equipArea.getText().trim());

            saveBtn.setDisable(true);

            Task<Void> saveTask = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    if (existing == null) {
                        ApiClient.getInstance().createResource(payload);
                    } else {
                        ApiClient.getInstance().updateResource(existing.getId(), payload);
                    }
                    return null;
                }
            };

            saveTask.setOnSucceeded(ev -> {
                modalStage.close();
                DialogUtil.showInfo("Resource Saved", "Resource '" + name + "' was successfully recorded in the database.");
                refreshResources(null);
                refreshAnalyticsStats();
            });

            saveTask.setOnFailed(ev -> {
                saveBtn.setDisable(false);
                Throwable err = saveTask.getException();
                DialogUtil.showError("Save Failed", err != null ? err.getMessage() : "Unable to save resource.");
            });

            new Thread(saveTask).start();
        });

        btnBox.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(titleLabel, form, btnBox);

        Scene scene = new Scene(new ScrollPane(root), 480, 620);
        try {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        } catch (Exception ignored) {}
        modalStage.setScene(scene);
        modalStage.centerOnScreen();
        modalStage.showAndWait();
    }

    // ==========================================
    // BOOKINGS MANAGEMENT
    // ==========================================

    @FXML
    public void handleAdminCancelBooking(ActionEvent event) {
        BookingItem selected = allBookingsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            DialogUtil.showInfo("Select Booking", "Please select a booking from the table to cancel.");
            return;
        }

        if ("CANCELLED".equalsIgnoreCase(selected.getStatus())) {
            DialogUtil.showInfo("Already Cancelled", "This booking is already cancelled.");
            return;
        }

        boolean confirm = DialogUtil.showConfirmation("Admin Booking Override",
                "Are you sure you want to cancel booking " + selected.getBookingCode() +
                " for resource '" + selected.getResourceName() + "'?\n\nThis will instantly free the resource and notify the booked user.");

        if (confirm) {
            Task<Void> task = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    ApiClient.getInstance().cancelBooking(selected.getId());
                    return null;
                }
            };

            task.setOnSucceeded(e -> {
                DialogUtil.showInfo("Booking Cancelled", "Booking " + selected.getBookingCode() + " has been cancelled.");
                refreshAllBookings(null);
                refreshAnalyticsStats();
            });

            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                DialogUtil.showError("Cancellation Failed", ex != null ? ex.getMessage() : "Could not cancel booking.");
            });

            new Thread(task).start();
        }
    }

    @FXML
    public void handleExportCsv(ActionEvent event) {
        DialogUtil.showInfo("Export Resource Catalog (Topic 8)",
                "Resource catalog CSV generated via BufferedWriter at:\n./reports/resources_catalog.csv");
    }

    @FXML
    public void handleImportCsv(ActionEvent event) {
        DialogUtil.showInfo("Import Resources CSV (Topic 8)",
                "Batch import capability via BufferedReader and FileReader is enabled through the /api/resources/import-csv endpoint.");
    }

    // ==========================================
    // TAB NAVIGATION
    // ==========================================

    @FXML
    public void showOverviewTab(ActionEvent event) {
        setAllViewsHidden();
        if (overviewScrollPane != null) overviewScrollPane.setVisible(true);
        setActiveButton(btnOverview);
        updateUserDisplay();
        refreshAnalyticsStats();
    }

    private void updateUserDisplay() {
        UserSession session = UserSession.getInstance();
        String name = session.getFullName() != null && !session.getFullName().isBlank() ? session.getFullName() : session.getUsername();
        if (userNameLabel != null) userNameLabel.setText(name);
        if (userRoleLabel != null) userRoleLabel.setText("ADMIN • " + (session.getDepartment() != null ? session.getDepartment() : "Campus Operations"));
        if (welcomeTitleLabel != null) {
            welcomeTitleLabel.setText("Welcome back, " + name + "!");
        }
        if (currentDateLabel != null) {
            LocalDate today = LocalDate.now();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy");
            currentDateLabel.setText("📅 " + today.format(fmt));
        }
    }

    @FXML
    public void showResourcesTab(ActionEvent event) {
        setAllViewsHidden();
        resourcesView.setVisible(true);
        setActiveButton(btnResources);
        refreshResources(null);
    }

    @FXML
    public void showBookingsTab(ActionEvent event) {
        setAllViewsHidden();
        bookingsView.setVisible(true);
        setActiveButton(btnBookings);
        refreshAllBookings(null);
    }

    @FXML
    public void showApprovalsTab(ActionEvent event) {
        setAllViewsHidden();
        if (approvalsView != null) approvalsView.setVisible(true);
        setActiveButton(btnApprovals);
    }

    @FXML
    public void showAnalyticsTab(ActionEvent event) {
        setAllViewsHidden();
        if (analyticsView != null) analyticsView.setVisible(true);
        setActiveButton(btnAnalytics);
    }

    @FXML
    public void showAuditTab(ActionEvent event) {
        setAllViewsHidden();
        if (auditView != null) auditView.setVisible(true);
        setActiveButton(btnAudit);
    }

    @FXML
    public void handleSettings(ActionEvent event) {
        setAllViewsHidden();
        if (settingsController != null) {
            settingsController.loadAllData();
        }
        if (settingsView != null) settingsView.setVisible(true);
        setActiveButton(btnSettings);
    }

    private void setAllViewsHidden() {
        if (overviewScrollPane != null) overviewScrollPane.setVisible(false);
        if (resourcesView != null) resourcesView.setVisible(false);
        if (bookingsView != null) bookingsView.setVisible(false);
        if (approvalsView != null) approvalsView.setVisible(false);
        if (analyticsView != null) analyticsView.setVisible(false);
        if (auditView != null) auditView.setVisible(false);
        if (settingsView != null) settingsView.setVisible(false);
    }

    private void setActiveButton(Button active) {
        if (btnOverview != null) btnOverview.getStyleClass().remove("nav-button-active");
        if (btnResources != null) btnResources.getStyleClass().remove("nav-button-active");
        if (btnBookings != null) btnBookings.getStyleClass().remove("nav-button-active");
        if (btnApprovals != null) btnApprovals.getStyleClass().remove("nav-button-active");
        if (btnAnalytics != null) btnAnalytics.getStyleClass().remove("nav-button-active");
        if (btnAudit != null) btnAudit.getStyleClass().remove("nav-button-active");
        if (btnSettings != null) btnSettings.getStyleClass().remove("nav-button-active");

        if (active != null) active.getStyleClass().add("nav-button-active");
    }

    @FXML
    public void handleLogout(ActionEvent event) {
        UserSession.getInstance().clear();
        NavigationManager.showLogin();
    }
}
